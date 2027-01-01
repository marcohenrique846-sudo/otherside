package com.marco.otherside.client.cyber;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.cyber.Cyber;
import com.marco.otherside.cyber.Implant;
import com.marco.otherside.cyber.ImplantItem;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The surgery at the Surgery Table (redone in 1.104.0). The player, on the chair, is seen from above, filling the height of the
 * screen: the chair lies back, the two arms hang over them, and the six parts of the body an implant goes in stand at the
 * sides, three and three, each a large hexagon (what is in place) with the implants that fit it in small ones, and a line that
 * draws itself to its place on the body. Below are the implants carried. A click (or dragging it to the body) puts one in: the
 * arms take it there, and when their claws arrive the server is asked; holding the click on one in place takes it out. Nothing
 * here is decided by the client but what is not worth asking ({@link Cyber#install}, {@link Cyber#remove} check it all again).
 * The button in the corner shows the body as an X-ray: bones, nerves and heart.
 */
public class SurgeryScreen extends Screen {

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/clinic.png");
    private static final ResourceLocation FLOOR = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/clinic_floor.png");

    private static final int COPPER = 0xFFC98A52;
    private static final int COPPER_LIGHT = 0xFFEBB985;
    private static final int CYAN = 0xFF74EEF0;
    private static final int RED = 0xFFFF5548;
    private static final int AMBER = 0xFFFFC04A;
    private static final int INK = 0xFFECE6E0;
    private static final int GREY = 0xFF9A928E;

    /** How long an operation takes: the claws on their way, and all of it. */
    private static final long REACH_MS = 640L;
    private static final long WORK_MS = 1550L;
    private static final long HOLD_MS = 560L;
    private static final long OUT_MS = 190L;

    /** In the chair's pixels: where the player's neck is, and how large one of their skin's pixels. */
    private static final float NECK = 37.0F;
    private static final float SKIN = 1.25F;

    private static final int GLYPH_MARK = 6;
    private static final int GLYPH_RAY = 7;

    /** A part of the body: its side and row, the drawing of it, and where on the body its line ends (pixels of the skin from the neck). */
    private record Place(Implant.Part part, int side, int row, int glyph, float x, float y) {
    }

    private static final Place[] PLACES = {
            new Place(Implant.Part.EYES, -1, 0, 0, -2.0F, -3.5F),
            new Place(Implant.Part.ARMS, -1, 1, 2, -6.0F, 7.5F),
            new Place(Implant.Part.LEGS, -1, 2, 5, -2.0F, 17.5F),
            new Place(Implant.Part.NERVES, 1, 0, 1, 1.0F, 0.0F),
            new Place(Implant.Part.CHEST, 1, 1, 3, 1.2F, 3.6F),
            new Place(Implant.Part.TORSO, 1, 2, 4, 2.4F, 9.0F),
    };

    /** An implant going in or coming out. */
    private static final class Operation {
        final Implant implant;
        final boolean in;
        final int slot;
        final long at = Util.getMillis();
        float fromX;
        float fromY;
        boolean asked;
        boolean done;
        long doneAt;
        long sparkAt;

        Operation(Implant implant, boolean in, int slot) {
            this.implant = implant;
            this.in = in;
            this.slot = slot;
        }
    }

    /** One kind of implant carried: where the first of them is, and how many. */
    private record Carried(Implant implant, int slot, int count) {
    }

    @Nullable
    private static BlockPos operating;
    private static boolean xray;

    private final BlockPos table;
    private final long openedAt = Util.getMillis();
    private long closingAt;
    @Nullable
    private Operation operation;
    private long failedAt;
    private long rayAt;
    private final ChairMesh.Arm[] arms = {new ChairMesh.Arm(-1), new ChairMesh.Arm(1)};

    /** The menu is laid out in its own units, {@link #k} of the window's each, so that it does not get lost in a large one. */
    private float k = 1.0F;
    private int w;
    private int h;
    private int cx;
    private float unit;
    private float floorY;
    private boolean narrow;
    private final Matrix4f view = new Matrix4f();

    // the mouse: where it is, what is under it, what it holds
    private float mx;
    private float my;
    @Nullable
    private Place overPlace;
    /** What is under the mouse, more closely: "big", "cell", "tray", "ray", "body" or null, and the implant there. */
    @Nullable
    private String over;
    @Nullable
    private Implant overImplant;
    private boolean overMark;
    @Nullable
    private Carried held;
    private float heldX;
    private float heldY;
    private boolean dragged;
    @Nullable
    private Place holding;
    private long holdAt;
    private String cardOf = "";

    public SurgeryScreen(BlockPos table) {
        super(Component.translatable("cyber.otherside.clinic.title"));
        this.table = table.immutable();
        operating = this.table;
    }

    /** Whether the local player is operating at the table at {@code pos} (its arms stand ready). */
    public static boolean operatingAt(BlockPos pos) {
        return operating != null && operating.equals(pos) && Minecraft.getInstance().screen instanceof SurgeryScreen;
    }

    @Override
    protected void init() {
        // larger in a large window, by steps that keep the pixels whole
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float most = Math.min(this.width / 520.0F, this.height / 290.0F);
        this.k = Math.max(1.0F, Mth.floor(most * gui) / Math.max(1.0F, gui));
        this.w = Mth.ceil(this.width / this.k);
        this.h = Mth.ceil(this.height / this.k);
        this.cx = this.w / 2;
        this.narrow = this.w < 400;
        this.unit = Math.min((this.h - 26) / 47.4F, (this.w / 2.0F - (this.narrow ? 76.0F : 128.0F)) / 12.5F);
        this.floorY = this.h * 0.5F + 23.4F * this.unit + 5.0F;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (this.closingAt == 0L) {
            this.closingAt = Util.getMillis();
            this.sound(SoundEvents.PISTON_CONTRACT, 1.7F, 0.25F);
        }
    }

    @Override
    public void removed() {
        operating = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            PacketDistributor.sendToServer(new Cyber.Action(Cyber.Action.LEAVE, 0, this.table));
            mc.gui.setOverlayMessage(Component.empty(), false); // ("press shift to get off", and what the menu showed itself)
        }
        super.removed();
    }

    @Override
    public void tick() {
        Player player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(this.table)) > Cyber.TABLE_REACH * Cyber.TABLE_REACH
                || !player.level().getBlockState(this.table).is(OtherSide.SURGERY_TABLE.get())) {
            super.onClose();
        }
    }

    // ---------------------------------------------------------------------
    // What is known
    // ---------------------------------------------------------------------

    private static int mask() {
        Cyber.Sync state = CyberClient.state();
        return state == null ? 0 : state.implants();
    }

    private static boolean has(Implant implant) {
        return (mask() & implant.bit()) != 0;
    }

    /** The implant in place in {@code part}. */
    @Nullable
    private static Implant in(Implant.Part part) {
        for (Implant implant : Implant.values()) {
            if (implant.part == part && has(implant)) {
                return implant;
            }
        }
        return null;
    }

    private static int count() {
        int n = 0;
        for (Implant implant : Implant.values()) {
            n += has(implant) ? 1 : 0;
        }
        return n;
    }

    private static boolean cyber() {
        return count() > 0;
    }

    private static List<Carried> carried() {
        List<Carried> out = new ArrayList<>();
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return out;
        }
        for (Implant implant : Implant.values()) {
            int first = -1;
            int n = 0;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.getItem() instanceof ImplantItem item && item.implant == implant) {
                    first = first < 0 ? slot : first;
                    n += stack.getCount();
                }
            }
            if (n > 0) {
                out.add(new Carried(implant, first, n));
            }
        }
        return out;
    }

    @Nullable
    private static Carried carried(Implant implant) {
        for (Carried one : carried()) {
            if (one.implant == implant) {
                return one;
            }
        }
        return null;
    }

    private static Place placeOf(Implant.Part part) {
        for (Place place : PLACES) {
            if (place.part == part) {
                return place;
            }
        }
        throw new IllegalArgumentException(part.name());
    }

    /** How much charge an implant has (0 to 1), or -1 if it needs none. */
    private static float charge(Implant implant) {
        Cyber.Sync state = CyberClient.state();
        if (state == null) {
            return -1.0F;
        }
        return switch (implant) {
            case NEURAL_ACCELERATOR -> state.active() > 0 ? state.active() / (float) Cyber.ACCEL_TICKS : 1.0F - Math.min(1.0F, state.cooldown() / (float) Cyber.ACCEL_COOLDOWN);
            case REBIRTH_CORE -> 1.0F - Math.min(1.0F, state.core() / (float) com.marco.otherside.cyber.Rebirth.WAIT);
            default -> -1.0F;
        };
    }

    /** What an implant's charge is doing now: a line for its card and its summary (null: it has none to speak of). */
    @Nullable
    private static Component chargeText(Implant implant) {
        Cyber.Sync state = CyberClient.state();
        if (state == null || charge(implant) < 0.0F) {
            return null;
        }
        if (implant == Implant.NEURAL_ACCELERATOR && state.active() > 0) {
            return Component.translatable("cyber.otherside.clinic.running", (state.active() + 19) / 20);
        }
        int left = (implant == Implant.NEURAL_ACCELERATOR ? state.cooldown() : state.core());
        if (left <= 0) {
            return Component.translatable("cyber.otherside.clinic.charged");
        }
        int seconds = (left + 19) / 20;
        return Component.translatable("cyber.otherside.clinic.drained", seconds >= 60 ? seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60 : seconds + " s");
    }

    // ---------------------------------------------------------------------
    // Where things are
    // ---------------------------------------------------------------------

    private float bigX(Place place) {
        return this.cx + place.side * (this.narrow ? 12.0F * this.unit + 45.0F : 12.5F * this.unit + 50.0F);
    }

    private float bigY(Place place) {
        float top = this.narrow ? 32.0F : 24.0F;
        float row = Math.min(78.0F, (this.h - 46.0F - top) / 3.0F);
        return (top + this.h - 46.0F) / 2.0F + (place.row - 1) * row;
    }

    /** The implants that go in a part, in their small frames; the nerves' second one is the mark on the back. */
    private static List<Implant> options(Implant.Part part) {
        List<Implant> out = new ArrayList<>();
        for (Implant implant : Implant.values()) {
            if (implant.part == part) {
                out.add(implant);
            }
        }
        return out;
    }

    private float cellX(Place place) {
        return this.bigX(place) - place.side * 27.0F;
    }

    private float cellY(Place place, int n) {
        return this.bigY(place) + (n == 0 ? -13.0F : 13.0F);
    }

    private float trayX(int n) {
        return this.cx + (n - 3) * 25.0F;
    }

    private float trayY() {
        return this.h - 29.0F;
    }

    /** For the demo's mouse: the middle of a part's large frame ("big.EYES"), a small one ("cell.EYES.1"), a carried one ("tray.0"), the corner ("ray"); in the window's units. */
    public double[] spot(String what) {
        String[] w = what.split("\\.");
        Place place = w[0].equals("big") || w[0].equals("cell") ? placeOf(Implant.Part.valueOf(w[1])) : null;
        float[] at = switch (w[0]) {
            case "big" -> new float[]{this.bigX(place), this.bigY(place)};
            case "cell" -> new float[]{this.cellX(place), this.cellY(place, Integer.parseInt(w[2]))};
            case "tray" -> new float[]{this.trayX(Integer.parseInt(w[1])), this.trayY()};
            case "ray" -> new float[]{18.0F, 17.0F};
            default -> new float[]{this.cx, this.h * 0.45F};
        };
        return new double[]{at[0] * this.k, at[1] * this.k};
    }

    /** Whether the mouse is in a hexagon of {@code size} there. */
    private boolean inside(float x, float y, float size) {
        float dx = Math.abs(this.mx - x);
        float dy = Math.abs(this.my - y);
        return dy <= size / 2.0F && dx <= size / 2.0F - dy / 2.0F;
    }

    /** A point of the chair (its pixels) on the screen, as it was last drawn. */
    private Vector3f onScreen(float x, float y, float z) {
        return this.view.transformPosition(new Vector3f(x, y, z)).div(this.k); // (it has the menu's own scale in it)
    }

    private Vector3f anchor(Place place) {
        boolean head = place.part == Implant.Part.EYES;
        return this.onScreen(place.x * SKIN, NECK - place.y * SKIN, head ? 4.0F : 1.5F);
    }

    /** The regions of the body (pixels of the skin) where a part's implant goes. */
    private static float[][] regions(Implant.Part part) {
        return switch (part) {
            case EYES -> new float[][]{{-4, -8, 4, 0}};
            case NERVES -> new float[][]{{-1.4F, -1, 1.4F, 1.2F}, {-1.0F, 5.2F, 1.0F, 11.5F}};
            case ARMS -> new float[][]{{-8, 0, -4, 12}, {4, 0, 8, 12}};
            case TORSO -> new float[][]{{-4, 0, 4, 12}};
            case LEGS -> new float[][]{{-4, 12, 4, 24}};
            case CHEST -> new float[][]{{-2.0F, 1.2F, 2.0F, 5.2F}};
        };
    }

    @Nullable
    private Place bodyAt() {
        float x = (this.mx - this.cx) / this.unit / SKIN;
        float y = (NECK - (this.floorY - this.my) / this.unit) / SKIN;
        for (Implant.Part part : new Implant.Part[]{Implant.Part.EYES, Implant.Part.CHEST, Implant.Part.NERVES, Implant.Part.ARMS, Implant.Part.LEGS, Implant.Part.TORSO}) {
            for (float[] r : regions(part)) {
                if (x >= r[0] && x < r[2] && y >= r[1] && y < r[3]) {
                    return placeOf(part);
                }
            }
        }
        return null;
    }

    /** What the mouse is over now. */
    private void look(float mouseX, float mouseY, long t) {
        this.mx = mouseX;
        this.my = mouseY;
        this.over = null;
        this.overPlace = null;
        this.overImplant = null;
        this.overMark = false;
        if (t < 900L || this.closingAt != 0L) {
            return;
        }
        List<Carried> tray = carried();
        for (int n = 0; n < tray.size(); n++) {
            if (this.inside(this.trayX(n), this.trayY(), 24.0F)) {
                this.over = "tray";
                this.overImplant = tray.get(n).implant;
                this.overPlace = placeOf(this.overImplant.part);
                return;
            }
        }
        if (this.inside(18.0F, 17.0F, 24.0F) || this.my < 29.0F && this.mx < 34.0F + this.font.width(Component.translatable("cyber.otherside.clinic.xray"))) {
            this.over = "ray";
            return;
        }
        for (Place place : PLACES) {
            List<Implant> options = options(place.part);
            for (int n = 0; n < 2; n++) {
                if (this.inside(this.cellX(place), this.cellY(place, n), 24.0F)) {
                    this.overPlace = place;
                    if (n < options.size()) {
                        this.over = "cell";
                        this.overImplant = options.get(n);
                    } else if (place.part == Implant.Part.NERVES) {
                        this.over = "cell";
                        this.overMark = true;
                    } else {
                        this.over = "big";
                    }
                    return;
                }
            }
            float x = this.bigX(place);
            float y = this.bigY(place);
            boolean text = !this.narrow && Math.abs(this.my - y) < 20.0F && (place.side < 0 ? this.mx < x : this.mx > x);
            if (this.inside(x, y, 40.0F) || text) {
                this.over = "big";
                this.overPlace = place;
                return;
            }
        }
        this.overPlace = this.bodyAt();
        if (this.overPlace != null) {
            this.over = "body";
        }
    }

    // ---------------------------------------------------------------------
    // Drawing
    // ---------------------------------------------------------------------

    /** How much of the menu is there: coming in, going out. */
    private float shown() {
        float in = Motion.smooth((Util.getMillis() - this.openedAt) / 320.0F);
        return this.closingAt == 0L ? in : in * (1.0F - Motion.smooth((Util.getMillis() - this.closingAt) / (float) OUT_MS));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (this.closingAt != 0L && Util.getMillis() - this.closingAt >= OUT_MS) {
            super.onClose();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.player instanceof net.minecraft.client.player.AbstractClientPlayer player)) {
            return;
        }
        long t = Util.getMillis() - this.openedAt;
        float shown = this.shown();
        this.look(mouseX / this.k, mouseY / this.k, t);
        this.work(mc);

        g.pose().pushPose();
        g.pose().scale(this.k, this.k, 1.0F);
        this.room(g, shown);
        this.chair(g, player, t, shown);
        // what follows lies over the body, whatever depth it had
        g.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        this.scan(g, t, shown);
        for (int i = 0; i < PLACES.length; i++) {
            this.line(g, PLACES[i], t, i, shown);
        }
        for (int i = 0; i < PLACES.length; i++) {
            this.cluster(g, PLACES[i], t, i, shown);
        }
        this.header(g, t, shown);
        this.tray(g, t, shown);
        this.flying(g, shown);
        this.card(g, player, shown);
        if (this.held != null && this.dragged) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 320.0F);
            Motion.glow(g, this.mx, this.my, 22.0F, 22.0F, Motion.alpha(0.35F, CYAN));
            this.icon(g, this.held.implant, this.mx, this.my, 1.15F, 1.0F);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    private void room(GuiGraphics g, float shown) {
        g.fill(0, 0, this.w, this.h, Motion.alpha(0.93F * shown, 0x0B0B0D));
        g.flush();
        RenderSystem.enableBlend();
        float leanX = (this.mx - this.cx) * 0.02F;
        float leanY = (this.my - this.h / 2.0F) * 0.02F;
        g.setColor(1.0F, 1.0F, 1.0F, 0.9F * shown);
        g.blit(FLOOR, 0, 0, leanX + 32.0F - this.cx % 64, leanY, this.w, this.h, 64, 64);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        // the lamp over the chair, and the dark round it
        float hum = 1.0F + 0.03F * Mth.sin(Motion.time() * 2.3F);
        Motion.glow(g, this.cx, this.h * 0.42F, this.w * 0.36F, this.h * 0.72F, Motion.alpha(0.40F * shown * hum, 0xE8B48A));
        Motion.glow(g, this.cx, this.h * 0.36F, this.w * 0.16F, this.h * 0.40F, Motion.alpha(0.20F * shown * hum, 0xFFF0DC));
        float side = this.w * 0.42F;
        Motion.across(g, 0, 0, side, this.h, Motion.alpha(0.92F * shown, 0x060608), 0x060608);
        Motion.across(g, this.w - side, 0, this.w, this.h, 0x060608, Motion.alpha(0.92F * shown, 0x060608));
        g.fillGradient(0, 0, this.w, 34, Motion.alpha(0.8F * shown, 0x060608), 0x060608);
        g.fillGradient(0, this.h - 64, this.w, this.h, 0x060608, Motion.alpha(0.9F * shown, 0x060608));
        Motion.motes(g, this.cx - this.w * 0.3F, 0, this.cx + this.w * 0.3F, this.h, 22, 5.0F, this.mx, this.my, 0.30F * shown, 0xFFD8B0, 0xBFEFF0);
    }

    /** The chair with the player on it and the arms, in depth. */
    private void chair(GuiGraphics g, net.minecraft.client.player.AbstractClientPlayer player, long t, float shown) {
        PoseStack pose = g.pose();
        // it comes as one sits down before it, and turns to be seen from above as it lies back
        float turned = Motion.smooth((t - 120L) / 900.0F);
        float flat = Motion.back((t - 260L) / 900.0F);
        flat = t < 260L ? 0.0F : flat;
        float leanX = Motion.ease("lean.x", 0.0F, (this.mx - this.cx) / this.w, 5.0F);
        float leanY = Motion.ease("lean.y", 0.0F, (this.my - this.h / 2.0F) / this.h, 5.0F);
        pose.pushPose();
        pose.translate(this.cx, this.floorY - 23.4F * this.unit, 200.0F);
        pose.mulPose(Axis.XP.rotationDegrees((1.0F - turned) * -14.0F + leanY * 4.0F));
        pose.mulPose(Axis.YP.rotationDegrees((1.0F - turned) * 30.0F - leanX * 7.0F));
        float size = this.unit * (0.93F + 0.07F * Motion.out(t / 700.0F));
        pose.scale(size, -size, size);
        pose.translate(0.0F, -23.4F, 0.0F);
        this.view.set(pose.last().pose());

        Lighting.setupForEntityInInventory();
        var buffers = g.bufferSource();
        boolean clear = shown < 0.995F;
        int argb = clear ? Motion.alpha(shown, 0xFFFFFF) : -1;
        RenderType solid = clear ? RenderType.entityTranslucentCull(ChairMesh.TEXTURE) : RenderType.entityCutout(ChairMesh.TEXTURE);
        int bright = 0xF000F0;
        float lit = (0.55F + 0.12F * Mth.sin(Motion.time() * 1.9F) + (this.operation != null ? 0.3F : 0.0F)) * shown;
        int l = Mth.clamp((int) (lit * 255.0F), 0, 255);
        int shine = 0xFF000000 | l << 16 | l << 8 | l;
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            VertexConsumer out = buffers.getBuffer(glow ? RenderType.eyes(ChairMesh.TEXTURE) : solid);
            int color = glow ? shine : argb;
            ChairMesh.draw(pose, out, "back", glow, bright, color);
            if (flat < 0.9F) { // the foot is left behind, under it
                pose.pushPose();
                pose.translate(0.0F, 0.0F, -30.0F * flat);
                ChairMesh.draw(pose, out, "base", glow, bright, color);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(0.0F, 20.8F, -3.7F);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F * flat));
            pose.translate(0.0F, -20.8F, 3.7F);
            ChairMesh.draw(pose, out, "seat", glow, bright, color);
            pose.popPose();
        }
        float ray = Motion.ease("ray", xray ? 1.0F : 0.0F, xray ? 1.0F : 0.0F, 7.0F);
        this.body(pose, buffers, player, flat, shown, ray);
        this.reach(t, flat);
        for (ChairMesh.Arm arm : this.arms) {
            VertexConsumer out = buffers.getBuffer(solid);
            arm.draw(pose, out, false, bright, argb);
            arm.draw(pose, out, true, bright, argb);
            arm.draw(pose, buffers.getBuffer(RenderType.eyes(ChairMesh.TEXTURE)), true, bright, shine);
        }
        g.flush();
        pose.popPose();
        Lighting.setupFor3DItems();
    }

    private static final ResourceLocation METAL = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/block/surgery_chair.png");
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    /** The player's own skin and shape, lying still, with their implants; with {@code ray} of the X-ray over it. */
    private void body(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers, net.minecraft.client.player.AbstractClientPlayer player,
                      float flat, float shown, float ray) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer)) {
            return;
        }
        var model = renderer.getModel();
        model.attackTime = 0.0F;
        model.crouching = false;
        model.riding = false;
        model.young = false;
        model.swimAmount = 0.0F;
        model.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        model.setAllVisible(true);
        model.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        float time = Motion.time();
        float legs = -1.45F * (1.0F - Mth.clamp(flat, 0.0F, 1.05F));
        boolean slim = player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        for (var part : new net.minecraft.client.model.geom.ModelPart[]{model.head, model.body, model.leftArm, model.rightArm, model.leftLeg, model.rightLeg}) {
            part.setRotation(0.0F, 0.0F, 0.0F);
        }
        // the head turns a little to the mouse, the legs come down with the seat
        model.head.yRot = (1.0F - ray) * -0.10F * Mth.clamp((this.mx - this.cx) / (this.w * 0.3F), -1.0F, 1.0F);
        model.leftLeg.xRot = legs;
        model.rightLeg.xRot = legs;
        model.leftLeg.zRot = -0.03F;
        model.rightLeg.zRot = 0.03F;
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);

        pose.pushPose();
        pose.translate(0.0F, NECK, -1.0F + 0.12F * Mth.sin(time * 1.5F));
        pose.pushPose();
        pose.scale(16.0F * SKIN, -16.0F * SKIN, -16.0F * SKIN);
        int tint = Motion.mix(0xFFFFFFFF, 0x5A58C8D8, ray);
        tint = Math.round((tint >>> 24) * shown) << 24 | tint & 0xFFFFFF;
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture())), 0xF000F0,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, tint);
        pose.popPose();

        // pixels of the skin, as its model has them: down from the neck, the front at -z
        pose.pushPose();
        pose.scale(SKIN, -SKIN, -SKIN);
        if (ray > 0.01F) {
            this.bones(pose, buffers, ray * shown);
        }
        if (flat > 0.9F) {
            for (Implant implant : Implant.values()) {
                float there = Motion.ease("in." + implant, has(implant) ? 1.0F : 0.0F, has(implant) ? 1.0F : 0.0F, 6.0F);
                if (there > 0.02F) {
                    this.implant(pose, buffers, implant, there, shown, slim);
                }
            }
            for (Place place : PLACES) {
                float on = Mth.clamp(Motion.hover("part." + place.part, this.lit(place)), 0.0F, 1.0F);
                if (on > 0.01F) {
                    float a = on * shown * (0.20F + 0.07F * Mth.sin(time * 5.0F));
                    VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                    for (float[] b : light(place.part, slim)) {
                        box(pose, out, b[0], b[1], b[2], b[3], b[4], b[5], Motion.alpha(a, CYAN), false);
                    }
                }
            }
        }
        pose.popPose();
        pose.popPose();
    }

    /** Whether a part is the one being looked at, dragged to or operated on. */
    private boolean lit(Place place) {
        if (this.operation != null) {
            return this.operation.implant.part == place.part;
        }
        if (this.held != null && this.dragged) {
            return this.held.implant.part == place.part;
        }
        return this.overPlace == place;
    }

    private static float[][] light(Implant.Part part, boolean slim) {
        float arm = slim ? 7.0F : 8.0F;
        return switch (part) {
            case EYES -> new float[][]{{-4.7F, -8.7F, -4.7F, 4.7F, 0.2F, 4.7F}};
            case NERVES -> new float[][]{{-1.6F, -0.6F, -2.7F, 1.6F, 11.6F, -2.3F}, {-4.0F, 0.2F, -2.7F, 4.0F, 1.4F, -2.3F}};
            case ARMS -> new float[][]{{-arm - 0.4F, -0.4F, -2.5F, -3.9F, 12.4F, 2.5F}, {3.9F, -0.4F, -2.5F, arm + 0.4F, 12.4F, 2.5F}};
            case TORSO -> new float[][]{{-4.3F, -0.1F, -2.5F, 4.3F, 12.1F, 2.5F}};
            case LEGS -> new float[][]{{-4.5F, 12.0F, -2.5F, 4.5F, 24.4F, 2.5F}};
            case CHEST -> new float[][]{{-2.5F, 1.1F, -2.8F, 2.5F, 6.1F, -2.3F}};
        };
    }

    /** An implant on the body: plates and lights laid over the skin, which settle on it as it goes in. */
    private void implant(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, Implant implant, float there, float shown, boolean slim) {
        float off = (1.0F - there) * 2.5F;
        float time = Motion.time();
        float beat = 0.75F + 0.25F * Mth.sin(time * 3.0F);
        int steel = Motion.alpha(shown * there, 0xFFFFFF);
        int dark = Motion.alpha(shown * there, 0x8C8C92);
        int copper = Motion.alpha(shown * there, 0xFFFFFF);
        pose.pushPose();
        pose.translate(0.0F, 0.0F, -off);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentCull(METAL));
        float arm = slim ? 7.0F : 8.0F;
        switch (implant) {
            case CYBER_OPTICS -> {
                for (int s = -1; s <= 1; s += 2) {
                    plate(pose, out, s * 2.0F - 1.3F, -4.8F, -4.75F, s * 2.0F + 1.3F, -2.4F, -3.9F, steel, STEEL);
                    plate(pose, out, s < 0 ? -4.75F : 3.2F, -4.1F, -4.45F, s < 0 ? -3.2F : 4.75F, -3.1F, -0.5F, dark, STEEL);
                }
                plate(pose, out, -0.8F, -4.0F, -4.6F, 0.8F, -3.3F, -3.9F, copper, BRASS);
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                for (int s = -1; s <= 1; s += 2) {
                    box(pose, glow, s * 2.0F - 0.8F, -4.3F, -4.85F, s * 2.0F + 0.8F, -2.9F, -4.7F, Motion.alpha(shown * there * beat, 0xFFC23A), true);
                }
            }
            case SCANNER_EYE -> {
                plate(pose, out, 0.4F, -5.2F, -4.9F, 3.6F, -2.0F, -3.9F, steel, STEEL);
                plate(pose, out, 3.4F, -4.4F, -4.45F, 4.8F, -2.8F, 1.5F, copper, BRASS);
                plate(pose, out, 2.6F, -7.4F, -4.4F, 4.5F, -5.0F, -3.9F, dark, STEEL);
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                float sweep = Mth.sin(time * 2.2F) * 0.7F;
                box(pose, glow, 1.0F, -4.6F, -5.0F, 3.0F, -2.6F, -4.85F, Motion.alpha(shown * there * 0.55F, 0x2C7CFF), true);
                box(pose, glow, 1.7F + sweep, -4.6F, -5.1F, 2.3F + sweep, -2.6F, -4.95F, Motion.alpha(shown * there, 0xB8F4FF), true);
            }
            case NEURAL_ACCELERATOR -> {
                plate(pose, out, -4.3F, -0.2F, -2.55F, 4.3F, 1.1F, 2.5F, dark, STEEL);
                plate(pose, out, -0.9F, -0.5F, -2.9F, 0.9F, 1.8F, -2.0F, steel, STEEL);
                for (int s = -1; s <= 1; s += 2) {
                    plate(pose, out, s * 3.0F - 0.6F, -0.4F, -2.8F, s * 3.0F + 0.6F, 1.3F, -2.0F, copper, BRASS);
                }
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                for (int i = 0; i < 5; i++) {
                    float x = (i - 2) * 1.5F;
                    float a = 0.45F + 0.55F * Math.max(0.0F, Mth.sin(time * 5.0F - i * 1.1F));
                    box(pose, glow, x - 0.4F, 0.2F, i == 2 ? -3.0F : i % 4 == 0 ? -2.9F : -2.65F, x + 0.4F, 0.8F, i == 2 ? -2.9F : i % 4 == 0 ? -2.8F : -2.55F,
                            Motion.alpha(shown * there * a, 0x50FF8C), true);
                }
            }
            case HYDRAULIC_ARMS -> {
                for (int s = -1; s <= 1; s += 2) {
                    float x0 = s < 0 ? -arm - 0.4F : 3.7F;
                    float x1 = s < 0 ? -3.7F : arm + 0.4F;
                    plate(pose, out, x0, 1.2F, -2.5F, x1, 3.4F, 2.5F, dark, STEEL);
                    plate(pose, out, x0, 7.0F, -2.6F, x1, 10.2F, 2.6F, steel, STEEL);
                    plate(pose, out, x0 + 0.5F, 4.7F, -2.7F, x1 - 0.5F, 6.2F, 0.0F, copper, BRASS);
                    plate(pose, out, (x0 + x1) / 2.0F - 1.3F, 3.2F, -2.9F, (x0 + x1) / 2.0F - 0.5F, 7.4F, -2.1F, steel, STEEL);
                    plate(pose, out, (x0 + x1) / 2.0F + 0.5F, 3.2F, -2.9F, (x0 + x1) / 2.0F + 1.3F, 7.4F, -2.1F, steel, STEEL);
                }
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                for (int s = -1; s <= 1; s += 2) {
                    float mid = s * (arm + 4.0F) / 2.0F;
                    box(pose, glow, mid - 1.0F, 8.2F, -2.75F, mid + 1.0F, 8.9F, -2.6F, Motion.alpha(shown * there * beat, CYAN), true);
                }
            }
            case SUBDERMAL_PLATING -> {
                for (int row = 0; row < 3; row++) {
                    for (int s = -1; s <= 1; s += 2) {
                        float y = 5.6F + row * 2.1F;
                        float x0 = s < 0 ? -3.7F + row * 0.25F : 0.25F;
                        float x1 = s < 0 ? -0.25F : 3.7F - row * 0.25F;
                        plate(pose, out, x0, y, -2.75F, x1, y + 1.8F, -1.9F, row == 1 ? dark : steel, STEEL);
                    }
                }
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                box(pose, glow, -0.15F, 5.8F, -2.45F, 0.15F, 11.6F, -2.3F, Motion.alpha(shown * there * 0.6F * beat, CYAN), true);
            }
            case REINFORCED_TENDONS -> {
                for (int s = -1; s <= 1; s += 2) {
                    plate(pose, out, s * 2.05F - 2.1F, 16.6F, -2.7F, s * 2.05F + 2.1F, 18.8F, 2.4F, copper, BRASS);
                    plate(pose, out, s * 2.05F - 1.2F, 17.0F, -3.1F, s * 2.05F + 1.2F, 18.4F, -2.4F, steel, STEEL);
                    plate(pose, out, s * 2.05F - 1.7F, 12.8F, -2.55F, s * 2.05F - 0.9F, 22.6F, -1.9F, dark, STEEL);
                    plate(pose, out, s * 2.05F + 0.9F, 12.8F, -2.55F, s * 2.05F + 1.7F, 22.6F, -1.9F, dark, STEEL);
                }
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                for (int s = -1; s <= 1; s += 2) {
                    box(pose, glow, s * 2.05F - 0.6F, 17.3F, -3.25F, s * 2.05F + 0.6F, 18.1F, -3.1F, Motion.alpha(shown * there * beat, CYAN), true);
                }
            }
            case REBIRTH_CORE -> {
                plate(pose, out, -1.9F, 1.7F, -2.6F, 1.9F, 5.5F, -1.9F, dark, STEEL);
                plate(pose, out, -1.4F, 2.2F, -3.0F, 1.4F, 5.0F, -2.5F, copper, BRASS);
                float pump = Mth.positiveModulo(time, 0.86F);
                pump = Math.max(0.0F, 1.0F - pump * 4.0F) + 0.6F * Math.max(0.0F, 1.0F - Math.abs(pump - 0.24F) * 8.0F);
                float charge = Math.max(0.15F, charge(Implant.REBIRTH_CORE));
                VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                float r = 0.85F + 0.2F * pump;
                box(pose, glow, -r, 3.6F - r, -3.15F, r, 3.6F + r, -3.0F, Motion.alpha(shown * there * (0.45F + 0.55F * charge), Motion.mix(0xFF8A1020, 0xFFFF4A6A, 0.3F + 0.7F * pump)), true);
            }
        }
        pose.popPose();
    }

    /** Patches of the chair's texture: plain steel, copper (found by tools/clinic_1104_chair.py and written in the texture's last rows). */
    private static final float[] STEEL = {0.0F, 120.0F, 8.0F, 128.0F};
    private static final float[] BRASS = {8.0F, 120.0F, 16.0F, 128.0F};

    private static void plate(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, int argb, float[] patch) {
        cuboid(pose, out, x0, y0, z0, x1, y1, z1, argb, 0xF000F0, patch[0] / 128.0F, patch[1] / 128.0F, patch[2] / 128.0F, patch[3] / 128.0F, false);
    }

    private static void box(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, int argb, boolean frontOnly) {
        cuboid(pose, out, x0, y0, z0, x1, y1, z1, argb, 0xF000F0, 0.0F, 0.0F, 1.0F, 1.0F, frontOnly);
    }

    private static void cuboid(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, int argb, int light,
                               float u0, float v0, float u1, float v1, boolean frontOnly) {
        PoseStack.Pose p = pose.last();
        float[][] faces = {
                {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1}, {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0}, {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0},
                {x1, y0, z1, x0, y0, z1, x0, y0, z0, x1, y0, z0, 0, -1, 0}, {x1, y1, z0, x0, y1, z0, x0, y1, z1, x1, y1, z1, 0, 1, 0}};
        for (int f = 0; f < (frontOnly ? 1 : 6); f++) {
            float[] a = faces[f];
            for (int i = 0; i < 4; i++) {
                out.addVertex(p.pose(), a[i * 3], a[i * 3 + 1], a[i * 3 + 2]).setColor(argb).setUv(i == 0 || i == 3 ? u1 : u0, i < 2 ? v0 : v1)
                        .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, a[12], a[13], a[14]);
            }
        }
    }

    /** Sends the arms where they should be: hanging over the body, leaning to the part looked at, or at work. */
    private void reach(long t, float flat) {
        float time = Motion.time();
        Operation op = this.operation;
        long since = op == null ? 0L : Util.getMillis() - op.at;
        Place at = op != null ? placeOf(op.implant.part) : this.held != null && this.dragged ? placeOf(this.held.implant.part) : this.overPlace;
        for (ChairMesh.Arm arm : this.arms) {
            int s = arm.side;
            float ph = s * 1.9F;
            Vector3f to = new Vector3f(s * (8.6F + 0.7F * Mth.sin(time * 0.9F + ph)), 35.5F + Mth.sin(time * 1.1F + ph) * 0.9F, 10.5F + Mth.sin(time * 0.7F + ph));
            Vector3f bend = new Vector3f(s * 0.45F, 1.0F, 0.0F); // (from above the shoulders, clear of the parts' frames)
            float open = 7.0F + 3.0F * Mth.sin(time * 0.8F + ph * 2.0F);
            float twist = s * (24.0F + 10.0F * Mth.sin(time * 0.6F + ph));
            if (at != null) {
                boolean pair = at.part == Implant.Part.ARMS || at.part == Implant.Part.LEGS;
                float x = pair ? s * Math.abs(at.x) * SKIN : at.x * SKIN * 0.5F + s * 2.0F;
                float y = NECK - at.y * SKIN;
                float z = at.part == Implant.Part.EYES ? 5.0F : 2.5F;
                if (op == null) {
                    if (pair || s == at.side) { // the nearer one leans to it
                        to.lerp(new Vector3f(x + s * 5.0F, y - 2.0F, z + 6.0F), 0.45F);
                        open += 6.0F;
                    }
                } else if (since < WORK_MS) {
                    int n = (int) (since / 110L);
                    boolean there = since > REACH_MS * 0.8F;
                    float jx = there ? (Mth.frac(Mth.sin(n * 12.9F + s) * 437.5F) - 0.5F) * 1.8F : 0.0F;
                    float jy = there ? (Mth.frac(Mth.sin(n * 78.2F + s) * 246.3F) - 0.5F) * 1.8F : 0.0F;
                    to.set(x + jx, y + jy, z + (there ? (n % 2) * 0.9F : 1.5F));
                    open = there ? 3.0F + 9.0F * (n % 2) : 10.0F;
                    twist = there ? s * 20.0F + jx * 40.0F : s * 20.0F;
                }
            }
            if (flat < 0.9F) { // folded until the chair lies down
                to.set(s * 16.0F, 21.0F, 2.0F);
            }
            boolean work = op != null && since < WORK_MS;
            float strength = work ? 190.0F : 60.0F;
            float damping = work ? 19.0F : 11.0F;
            arm.claws.set(Motion.spring("arm.x" + s, s * 17.5F, to.x, strength, damping), Motion.spring("arm.y" + s, 11.4F, to.y, strength, damping),
                    Motion.spring("arm.z" + s, 0.3F, to.z, strength, damping));
            arm.bend.set(bend);
            arm.open = Motion.spring("arm.open" + s, 5.0F, open, 260.0F, 18.0F);
            arm.twist = Motion.spring("arm.twist" + s, 0.0F, twist, 120.0F, 14.0F);
            arm.reach();
        }
    }

    // ---------------------------------------------------------------------
    // The X-ray
    // ---------------------------------------------------------------------

    private static final int BONE = 0xE8F4F0;
    private static final int NERVE = 0xFFC84A;

    /** Bones, nerves with their pulses and the beating heart, in the plane just before the body (pixels of the skin). */
    private void bones(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers, float ray) {
        pose.pushPose();
        pose.translate(0.0F, 0.0F, -4.3F);
        Rays r = new Rays(buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), pose.last(), ray);
        float time = Motion.time();
        // the skull
        r.rect(-3.0F, -7.6F, 3.0F, -2.0F, BONE, 0.95F);
        r.rect(-2.6F, -8.0F, 2.6F, -7.6F, BONE, 0.95F);
        r.rect(-2.3F, -5.6F, -0.6F, -4.0F, 0x0A1620, 1.0F);
        r.rect(0.6F, -5.6F, 2.3F, -4.0F, 0x0A1620, 1.0F);
        r.rect(-0.4F, -3.6F, 0.4F, -2.9F, 0x0A1620, 1.0F);
        r.rect(-2.2F, -1.8F, 2.2F, -0.9F, BONE, 0.95F);
        for (float y = -0.6F; y < 11.0F; y += 0.95F) {
            r.rect(-0.5F, y, 0.5F, y + 0.65F, BONE, 0.9F);
        }
        for (int s = -1; s <= 1; s += 2) {
            r.line(0.0F, 0.5F, s * 4.2F, 0.3F, 0.5F, BONE, 0.9F);
            for (int i = 0; i < 6; i++) {
                float y = 1.5F + i * 1.05F;
                float wide = 3.4F - Math.max(0, i - 3) * 0.4F;
                r.line(0.0F, y, s * wide * 0.7F, y + 0.2F, 0.34F, BONE, 0.8F);
                r.line(s * wide * 0.7F, y + 0.2F, s * wide, y + 0.9F, 0.34F, BONE, 0.8F);
            }
            r.line(s * 3.4F, 10.3F, s * 0.5F, 11.8F, 0.7F, BONE, 0.9F);
            r.line(s * 3.4F, 10.3F, s * 2.0F, 12.3F, 0.7F, BONE, 0.9F);
            r.line(s * 4.5F, 0.6F, s * 5.9F, 5.9F, 0.8F, BONE, 0.95F);
            r.line(s * 5.5F, 6.4F, s * 5.4F, 10.7F, 0.45F, BONE, 0.9F);
            r.line(s * 6.4F, 6.4F, s * 6.5F, 10.7F, 0.45F, BONE, 0.9F);
            for (int f = 0; f < 4; f++) {
                r.rect(s * (5.1F + f * 0.55F) - 0.16F, 11.0F, s * (5.1F + f * 0.55F) + 0.16F, 12.2F, BONE, 0.85F);
            }
            r.line(s * 2.0F, 12.4F, s * 2.0F, 17.7F, 0.9F, BONE, 0.95F);
            r.rect(s * 2.0F - 0.7F, 17.9F, s * 2.0F + 0.7F, 18.7F, BONE, 0.95F);
            r.line(s * 1.6F, 18.9F, s * 1.6F, 23.1F, 0.7F, BONE, 0.95F);
            r.line(s * 2.6F, 18.9F, s * 2.6F, 23.1F, 0.35F, BONE, 0.85F);
            r.rect(s * 2.1F - 1.2F, 23.2F, s * 2.1F + 1.2F, 23.8F, BONE, 0.95F);
        }
        float[][][] nerves = {
                {{0, -3.5F}, {0, 5}, {0, 10.6F}}, {{0, 0.8F}, {-3.0F, 1.0F}, {-5.2F, 2.0F}, {-5.2F, 7.0F}, {-6.4F, 12.0F}}, {{0, 0.8F}, {3.0F, 1.0F}, {5.2F, 2.0F}, {5.2F, 7.0F}, {6.4F, 12.0F}},
                {{0, 10.6F}, {-1.4F, 12.2F}, {-2.8F, 15.0F}, {-2.0F, 23.0F}}, {{0, 10.6F}, {1.4F, 12.2F}, {2.8F, 15.0F}, {2.0F, 23.0F}}};
        for (int n = 0; n < nerves.length; n++) {
            float[][] path = nerves[n];
            for (int i = 0; i + 1 < path.length; i++) {
                r.line(path[i][0], path[i][1], path[i + 1][0], path[i + 1][1], 0.26F, NERVE, 0.55F);
            }
            for (int p = 0; p < 2; p++) {
                float[] at = along(path, Motion.smooth(Mth.frac(time * 0.6F + n * 0.27F + p * 0.5F)));
                r.rect(at[0] - 0.6F, at[1] - 0.6F, at[0] + 0.6F, at[1] + 0.6F, NERVE, 0.35F);
                r.rect(at[0] - 0.3F, at[1] - 0.3F, at[0] + 0.3F, at[1] + 0.3F, 0xFFF4C8, 1.0F);
            }
        }
        float pump = Mth.positiveModulo(time, 0.86F);
        pump = Math.max(0.0F, 1.0F - pump * 4.0F) + 0.6F * Math.max(0.0F, 1.0F - Math.abs(pump - 0.24F) * 8.0F);
        float e = 0.8F + 0.25F * pump;
        r.rect(0.6F - e * 1.3F, 3.5F - e * 1.2F, 0.6F + e * 1.3F, 3.5F + e * 1.4F, 0xFF3A4A, 0.28F);
        r.rect(0.6F - e, 3.5F - e * 0.9F, 0.6F + e, 3.5F + e, 0xFF4A55, 0.95F);
        pose.popPose();
    }

    /** Flat pieces of the X-ray, all in one batch. */
    private record Rays(VertexConsumer out, PoseStack.Pose pose, float ray) {
        void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int rgb, float alpha) {
            int argb = Motion.alpha(alpha * this.ray, rgb);
            float[] p = {ax, ay, bx, by, cx, cy, dx, dy};
            for (int i = 0; i < 4; i++) {
                this.out.addVertex(this.pose.pose(), p[i * 2], p[i * 2 + 1], 0.0F).setColor(argb).setUv(0.5F, 0.5F)
                        .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(this.pose, 0.0F, 0.0F, -1.0F);
            }
        }

        void rect(float x0, float y0, float x1, float y1, int rgb, float alpha) {
            this.quad(x0, y0, x0, y1, x1, y1, x1, y0, rgb, alpha);
        }

        void line(float x0, float y0, float x1, float y1, float w, int rgb, float alpha) {
            float dx = x1 - x0;
            float dy = y1 - y0;
            float length = Math.max(0.001F, Mth.sqrt(dx * dx + dy * dy));
            float nx = -dy / length * w / 2.0F;
            float ny = dx / length * w / 2.0F;
            this.quad(x0 - nx, y0 - ny, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, rgb, alpha);
        }
    }

    /** The point at {@code p} (0 to 1) along a path. */
    private static float[] along(float[][] path, float p) {
        float want = 0.0F;
        for (int i = 0; i + 1 < path.length; i++) {
            want += (float) Math.hypot(path[i + 1][0] - path[i][0], path[i + 1][1] - path[i][1]);
        }
        want *= p;
        for (int i = 0; i + 1 < path.length; i++) {
            float length = (float) Math.hypot(path[i + 1][0] - path[i][0], path[i + 1][1] - path[i][1]);
            if (want <= length) {
                float q = length == 0.0F ? 0.0F : want / length;
                return new float[]{Mth.lerp(q, path[i][0], path[i + 1][0]), Mth.lerp(q, path[i][1], path[i + 1][1])};
            }
            want -= length;
        }
        return path[path.length - 1];
    }

    /** The light that runs down the body as the chair lies back (and again when the X-ray is switched). */
    private void scan(GuiGraphics g, long t, float shown) {
        float p = this.rayAt == 0L ? (t - 650L) / 900.0F : (Util.getMillis() - this.rayAt) / 600.0F;
        if (p <= 0.0F || p >= 1.0F) {
            return;
        }
        float y = Mth.lerp(Motion.smooth(p), this.onScreen(0.0F, 47.0F, 2.0F).y, this.onScreen(0.0F, 6.0F, 2.0F).y);
        float half = 13.0F * this.unit;
        float a = shown * Mth.sin(p * Mth.PI);
        Motion.across(g, this.cx - half, y - 0.5F, this.cx, y + 0.5F, CYAN & 0xFFFFFF, Motion.alpha(a, CYAN));
        Motion.across(g, this.cx, y - 0.5F, this.cx + half, y + 0.5F, Motion.alpha(a, CYAN), CYAN & 0xFFFFFF);
        Motion.glow(g, this.cx, y, half, 9.0F, Motion.alpha(0.35F * a, CYAN));
    }

    // ---------------------------------------------------------------------
    // The parts at the sides
    // ---------------------------------------------------------------------

    private static float arriving(long t, int i) {
        return (t - 780L - i % 3 * 120L - i / 3 * 60L) / 460.0F;
    }

    /** From a part's hexagon to its place on the body: straight, slanting, straight; ended by a small square. */
    private void line(GuiGraphics g, Place place, long t, int i, float shown) {
        float drawn = Motion.smooth(arriving(t, i) - 0.25F);
        if (drawn <= 0.0F) {
            return;
        }
        float on = Mth.clamp(Motion.hover("line." + place.part, this.lit(place)), 0.0F, 1.0F);
        boolean installed = in(place.part) != null;
        int color = Motion.alpha((installed ? 0.95F : 0.62F + 0.38F * on) * shown, Motion.mix(installed ? COPPER_LIGHT : COPPER, CYAN, on));
        Vector3f to = this.anchor(place);
        int s = place.side;
        float x0 = this.bigX(place) - s * 20.0F;
        float y0 = this.bigY(place);
        float drop = Math.abs(to.y - y0);
        float room = Math.abs(x0 - to.x) - 34.0F;
        float slant = Math.min(drop, Math.max(4.0F, room));
        float x2 = to.x + s * 7.0F;
        float[][] path = {{x0, y0}, {x2 + s * slant, y0}, {x2, to.y}, {to.x + s * 2.5F, to.y}};
        float total = 0.0F;
        for (int n = 0; n < 3; n++) {
            total += (float) Math.hypot(path[n + 1][0] - path[n][0], path[n + 1][1] - path[n][1]);
        }
        float left = total * drawn;
        for (int n = 0; n < 3 && left > 0.0F; n++) {
            float length = (float) Math.hypot(path[n + 1][0] - path[n][0], path[n + 1][1] - path[n][1]);
            float q = length <= 0.0F ? 1.0F : Math.min(1.0F, left / length);
            float ex = Mth.lerp(q, path[n][0], path[n + 1][0]);
            float ey = Mth.lerp(q, path[n][1], path[n + 1][1]);
            Motion.line(g, path[n][0], path[n][1] + 0.75F, ex, ey + 0.75F, 2.0F, Motion.alpha(0.45F * shown, 0x000000), Motion.alpha(0.45F * shown, 0x000000));
            if (on > 0.02F) {
                Motion.line(g, path[n][0], path[n][1], ex, ey, 4.0F, Motion.alpha(0.18F * on * shown, CYAN), Motion.alpha(0.18F * on * shown, CYAN));
            }
            Motion.line(g, path[n][0], path[n][1], ex, ey, 1.0F, color, color);
            left -= length;
        }
        if (drawn < 1.0F) {
            return;
        }
        // lights running to the body: slow where an implant is in, quick where one is looked at or at work
        int lights = installed || on > 0.05F ? 2 : 0;
        float speed = this.operation != null && this.operation.implant.part == place.part ? 1.6F : 0.35F + 0.5F * on;
        float phase = this.running(place, speed);
        for (int n = 0; n < lights; n++) {
            float[] at = along(path, Mth.frac(phase + n / 2.0F));
            int rgb = on > 0.5F ? 0xE8FFFF : 0xFFE2BC;
            float a = shown * (installed ? 1.0F : on);
            Motion.glow(g, at[0], at[1], 6.0F, 6.0F, Motion.alpha(0.45F * a, rgb));
            Motion.box(g, at[0] - 1.0F, at[1] - 1.0F, at[0] + 1.0F, at[1] + 1.0F, Motion.alpha(a, rgb));
        }
        float half = 2.5F + 0.8F * on;
        Motion.box(g, to.x - half - 1.0F, to.y - half - 1.0F, to.x + half + 1.0F, to.y + half + 1.0F, Motion.alpha(0.75F * shown, 0x0A0A0C));
        Motion.box(g, to.x - half, to.y - half, to.x + half, to.y + half, color);
        if (!installed) {
            Motion.box(g, to.x - half + 1.0F, to.y - half + 1.0F, to.x + half - 1.0F, to.y + half - 1.0F, Motion.alpha(0.9F * shown, 0x14181C));
        } else {
            Motion.glow(g, to.x, to.y, 9.0F, 9.0F, Motion.alpha(0.3F * shown, on > 0.5F ? CYAN : COPPER_LIGHT));
        }
    }

    private final float[] phases = new float[Implant.Part.values().length];

    /** How far the lights of a part's line have run (kept, for their speed changes). */
    private float running(Place place, float speed) {
        return this.phases[place.part.ordinal()] = Mth.frac(this.phases[place.part.ordinal()] + Motion.dt() * speed);
    }

    private void hex(GuiGraphics g, float x, float y, int size, float scale, int plate, int frame, float alpha) {
        g.flush();
        RenderSystem.enableBlend();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        pose.scale(scale, scale, 1.0F);
        pose.translate(-size / 2.0F, -size / 2.0F, 0.0F);
        int u = size == 40 ? 0 : 80;
        int v = size == 12 ? 24 : 0;
        g.setColor((plate >> 16 & 255) / 255.0F, (plate >> 8 & 255) / 255.0F, (plate & 255) / 255.0F, alpha);
        g.blit(SHEET, 0, 0, u + size, v, size, size, 128, 128);
        g.setColor((frame >> 16 & 255) / 255.0F, (frame >> 8 & 255) / 255.0F, (frame & 255) / 255.0F, alpha * (frame >>> 24) / 255.0F);
        g.blit(SHEET, 0, 0, u, v, size, size, 128, 128);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }

    private void glyph(GuiGraphics g, int which, float x, float y, float scale, float bright, float alpha) {
        g.flush();
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.setColor(bright, bright, bright, alpha);
        g.blit(SHEET, -8, -8, which * 16, 48, 16, 16, 128, 128);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }

    /** An implant's icon round a point; {@code bright} under 1 darkens it to a shape. */
    private void icon(GuiGraphics g, Implant implant, float x, float y, float scale, float bright) {
        g.flush();
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.pose().translate(-8.0F, -8.0F, 0.0F);
        g.setColor(bright, bright, bright * 1.05F, 1.0F);
        g.renderItem(new ItemStack(Cyber.item(implant)), 0, 0);
        g.flush();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
    }

    /** One and a half as large, or as near to it as keeps the pixels whole. */
    private float large() {
        float real = (float) Minecraft.getInstance().getWindow().getGuiScale() * this.k;
        return Math.max(1.0F, Math.round(1.5F * real) / real);
    }

    private void cluster(GuiGraphics g, Place place, long t, int i, float shown) {
        float in = arriving(t, i);
        if (in <= 0.0F) {
            return;
        }
        float fade = Motion.ease("fade." + place.part, 1.0F, this.underCard(place) ? 0.16F : 1.0F, 14.0F);
        float alpha = Motion.smooth(in * 1.6F) * shown;
        float pop = 0.6F + 0.4F * Motion.back(in);
        float on = Mth.clamp(Motion.hover("place." + place.part, this.lit(place)), 0.0F, 1.2F);
        float shake = Motion.spring("shake." + place.part, 0.0F, 0.0F, 900.0F, 16.0F);
        float x = this.bigX(place) + shake;
        float y = this.bigY(place);
        Implant installed = in(place.part);
        int frame = Motion.mix(installed != null ? COPPER_LIGHT : COPPER, CYAN, on);

        // the implants that fit here
        List<Implant> options = options(place.part);
        float whole = alpha;
        alpha *= fade;
        for (int n = 0; n < 2; n++) {
            this.cell(g, place, n < options.size() ? options.get(n) : null, n, in, whole, fade);
        }

        if (on > 0.02F || installed != null) {
            Motion.glow(g, x, y, 34.0F, 34.0F, Motion.alpha(alpha * (0.10F + 0.22F * Math.min(1.0F, on)), on > 0.3F ? CYAN : COPPER_LIGHT));
        }
        float swell = pop * (1.0F + 0.06F * on);
        this.hex(g, x, y, 40, swell, Motion.mix(0xFFFFFFFF, 0xFFB8E8EC, Math.min(1.0F, on)), frame, alpha);
        float size = this.large();
        if (installed != null && !(this.operation != null && this.operation.implant == installed && !this.operation.in && this.operation.done)) {
            float landed = Motion.spring("big." + installed, 0.3F, 1.0F, 300.0F, 17.0F);
            this.icon(g, installed, x, y - (charge(installed) >= 0.0F ? 2.0F : 0.0F), size * landed * pop * Math.min(1.0F, whole), 0.25F + 0.75F * fade);
            float charge = charge(installed);
            if (charge >= 0.0F) { // a small battery under it
                float full = Mth.clamp(Motion.ease("charge." + installed, 0.0F, charge, 6.0F), 0.0F, 1.0F);
                int c = charge < 0.999F ? Motion.mix(RED, AMBER, charge) : CYAN;
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 200.0F);
                Motion.box(g, x - 9.0F, y + 11.0F, x + 9.0F, y + 15.0F, Motion.alpha(alpha, 0x08090B));
                Motion.box(g, x - 8.0F, y + 12.0F, x - 8.0F + 16.0F * full, y + 14.0F, Motion.alpha(alpha * (charge < 0.999F ? 0.7F + 0.3F * Mth.sin(Motion.time() * 6.0F) : 0.9F), c));
                g.pose().popPose();
            }
        } else {
            this.glyph(g, place.glyph, x, y, size * pop, 0.72F + 0.28F * Math.min(1.0F, on), alpha * (0.75F + 0.25F * Math.min(1.0F, on)));
        }
        // taking it out: a red light goes round the frame while the click is held
        float hold = this.holding == place ? Mth.clamp((Util.getMillis() - this.holdAt) / (float) HOLD_MS, 0.0F, 1.0F) : 0.0F;
        hold = Motion.ease("hold." + place.part, 0.0F, hold, hold > 0.0F ? 60.0F : 12.0F);
        if (hold > 0.01F) {
            float[][] round = {{0, -19}, {9.5F, -19}, {19, 0}, {9.5F, 19}, {-9.5F, 19}, {-19, 0}, {-9.5F, -19}, {0, -19}};
            float left = hold * 7.0F;
            for (int n = 0; n < 7 && left > 0.0F; n++, left -= 1.0F) {
                float q = Math.min(1.0F, left);
                float ex = x + Mth.lerp(q, round[n][0], round[n + 1][0]);
                float ey = y + Mth.lerp(q, round[n][1], round[n + 1][1]);
                Motion.line(g, x + round[n][0], y + round[n][1], ex, ey, 2.0F, Motion.alpha(alpha, RED), Motion.alpha(alpha, RED));
            }
            Motion.glow(g, x, y, 26.0F, 26.0F, Motion.alpha(0.35F * hold * alpha, RED));
        }
        this.words(g, place, installed, x, y, Math.min(1.0F, on), in, alpha);
    }

    /** One of the small frames: an implant that fits here, the mark on the back, or nothing (and then hardly there). */
    private void cell(GuiGraphics g, Place place, @Nullable Implant implant, int n, float in, float whole, float fade) {
        float alpha = whole * fade;
        boolean mark = implant == null && place.part == Implant.Part.NERVES;
        float come = Motion.back(in - 0.2F - n * 0.15F);
        if (in - 0.2F - n * 0.15F <= 0.0F) {
            return;
        }
        float x = this.cellX(place) + Motion.spring("shake.cell" + place.part + n, 0.0F, 0.0F, 900.0F, 16.0F);
        float y = this.cellY(place, n);
        if (implant == null && !mark) {
            this.hex(g, x, y, 24, 0.9F * come, 0xFF8A8A8A, 0x59A07858, 0.55F * alpha);
            this.hex(g, x, y, 12, come, 0xFF707070, 0x59A07858, 0.5F * alpha);
            return;
        }
        boolean there = mark ? has(Implant.NEURAL_ACCELERATOR) : has(implant);
        boolean shownMark = (mask() & Cyber.Sync.SPINE) != 0;
        boolean carried = implant != null && carried(implant) != null;
        boolean under = this.overPlace == place && "cell".equals(this.over) && (mark ? this.overMark : this.overImplant == implant);
        float on = Mth.clamp(Motion.hover("cell." + place.part + n, under), 0.0F, 1.2F);
        int frame = mark ? there ? shownMark ? 0xFF5CF090 : COPPER : 0xFF5A4A42 : there ? CYAN : carried ? COPPER_LIGHT : 0xFF6A5446;
        if (carried && !there) {
            Motion.glow(g, x, y, 20.0F, 20.0F, Motion.alpha(alpha * (0.16F + 0.10F * Mth.sin(Motion.time() * 3.0F)), COPPER_LIGHT));
        }
        this.hex(g, x, y, 24, come * (1.0F + 0.10F * on), 0xFFFFFFFF, Motion.mix(frame, CYAN, Math.min(1.0F, on)), alpha);
        float bright = (there || carried ? 1.0F : 0.26F + 0.2F * Math.min(1.0F, on)) * (0.25F + 0.75F * fade);
        if (mark) {
            this.glyph(g, GLYPH_MARK, x, y, come, there ? shownMark ? 1.0F : 0.6F : 0.3F, alpha);
        } else {
            this.icon(g, implant, x, y, come * Math.min(1.0F, whole), bright);
        }
        if (there && !mark) { // in place: a light on its frame
            Motion.glow(g, x, y + 10.5F, 6.0F, 5.0F, Motion.alpha(0.6F * alpha, CYAN));
            Motion.box(g, x - 2.0F, y + 10.0F, x + 2.0F, y + 12.0F, Motion.alpha(alpha, 0xE0FFFF));
        }
    }

    /** A part's name, and what it has. */
    private void words(GuiGraphics g, Place place, @Nullable Implant installed, float x, float y, float on, float in, float alpha) {
        if (alpha < 0.05F) {
            return;
        }
        int s = place.side;
        float slide = (1.0F - Motion.out(in)) * 14.0F * s;
        Component name = Component.translatable("cyber.otherside.part." + place.part.key());
        int title = Motion.alpha(alpha, Motion.mix(COPPER_LIGHT, CYAN, on));
        if (this.narrow) { // no room beside it: its name over it
            float wide = this.font.width(name);
            float left = Mth.clamp(s < 0 ? x + 13.0F - wide : x - 13.0F, 2.0F, this.w - wide - 2.0F); // (clear of the small ones)
            this.text(g, name.getVisualOrderText(), left, y - 29.0F, title);
            return;
        }
        int room = (int) (s < 0 ? x - 24.0F - 7.0F : this.w - 7.0F - x - 24.0F);
        float edge = x + s * 24.0F + slide;
        List<FormattedCharSequence> head = this.font.split(name, room);
        List<FormattedCharSequence> what = new ArrayList<>(this.font.split(installed != null ? Component.translatable("item.otherside." + installed.key())
                : Component.translatable("cyber.otherside.empty"), room));
        int first = what.size();
        Component charge = installed == null || charge(installed) >= 0.999F ? null : chargeText(installed);
        if (charge != null) {
            what.addAll(this.font.split(charge, room));
        }
        float ty = y - 3.0F - head.size() * 9.0F;
        for (FormattedCharSequence line : head) {
            this.text(g, line, s < 0 ? edge - this.font.width(line) : edge, ty, title);
            ty += 9.0F;
        }
        float rule = Math.min(room, 110.0F) * Motion.out(in - 0.1F);
        int bar = Motion.alpha(alpha * (0.55F + 0.45F * on), Motion.mix(COPPER, CYAN, on));
        Motion.across(g, s < 0 ? edge - rule : edge, y - 1.5F, s < 0 ? edge : edge + rule, y - 0.5F, s < 0 ? bar & 0xFFFFFF : bar, s < 0 ? bar : bar & 0xFFFFFF);
        ty = y + 2.0F;
        for (int n = 0; n < what.size() && n < 4; n++) {
            FormattedCharSequence line = what.get(n);
            this.text(g, line, s < 0 ? edge - this.font.width(line) : edge, ty, Motion.alpha(alpha, n >= first ? AMBER : installed != null ? INK : GREY));
            ty += 9.0F;
        }
    }

    private void text(GuiGraphics g, FormattedCharSequence line, float x, float y, int color) {
        if ((color >>> 24) > 10) { // (nearly clear, the game would draw it solid)
            g.drawString(this.font, line, Math.round(x), Math.round(y), color, true);
        }
    }

    // ---------------------------------------------------------------------
    // Above and below
    // ---------------------------------------------------------------------

    private void header(GuiGraphics g, long t, float shown) {
        float in = Motion.out((t - 200L) / 600.0F);
        float alpha = in * shown;
        int wide = this.font.width(this.title);
        this.text(g, this.title.getVisualOrderText(), this.cx - wide / 2.0F, 6.0F, Motion.alpha(alpha, INK));
        if (!this.narrow) {
            float reach = Math.min(74.0F, this.w * 0.14F) * in;
            for (int s = -1; s <= 1; s += 2) {
                float x = this.cx + s * (wide / 2.0F + 8.0F);
                int bar = Motion.alpha(0.9F * alpha, COPPER);
                Motion.across(g, Math.min(x, x + s * reach), 9.5F, Math.max(x, x + s * reach), 10.5F, s < 0 ? bar & 0xFFFFFF : bar, s < 0 ? bar : bar & 0xFFFFFF);
                Motion.box(g, x - 1.5F, 8.5F, x + 1.5F, 11.5F, Motion.alpha(alpha, COPPER_LIGHT));
            }
        }
        // the corner: the X-ray
        boolean under = "ray".equals(this.over);
        float on = Mth.clamp(Motion.hover("ray.on", under), 0.0F, 1.0F);
        float slide = (1.0F - in) * -20.0F;
        int frame = Motion.mix(xray ? CYAN : COPPER, CYAN, on);
        if (xray || on > 0.02F) {
            Motion.glow(g, 18.0F + slide, 17.0F, 24.0F, 24.0F, Motion.alpha(0.22F * alpha * Math.max(on, xray ? 1.0F : 0.0F), CYAN));
        }
        this.hex(g, 18.0F + slide, 17.0F, 24, 1.0F + 0.08F * on, 0xFFFFFFFF, frame, alpha);
        this.glyph(g, GLYPH_RAY, 18.0F + slide, 17.0F, 1.0F, xray ? 1.0F : 0.65F + 0.35F * on, alpha);
        if (!this.narrow) {
            this.text(g, Component.translatable("cyber.otherside.clinic.xray").getVisualOrderText(), 34.0F + slide, 13.0F,
                    Motion.alpha(alpha, xray ? CYAN : Motion.mix(COPPER_LIGHT, CYAN, on)));
        }
        // the other corner: what the player is, and how many parts are taken
        boolean cyber = cyber();
        Component race = Component.translatable(cyber ? "race.otherside.race.cyber" : "race.otherside.race.human");
        float right = this.w - 8.0F + (1.0F - in) * 20.0F;
        float change = Motion.ease("race", cyber ? 1.0F : 0.0F, cyber ? 1.0F : 0.0F, 3.0F);
        this.text(g, race.getVisualOrderText(), right - this.font.width(race), 7.0F, Motion.alpha(alpha, Motion.mix(GREY, CYAN, change)));
        int parts = Implant.Part.values().length;
        for (int n = 0; n < parts; n++) {
            boolean full = n < count();
            float x = right - (parts - n) * 8.0F + 1.0F;
            float fill = Motion.hover("pip" + n, full);
            Motion.box(g, x, 19.0F, x + 6.0F, 22.0F, Motion.alpha(alpha, 0x2A2624));
            if (fill > 0.01F) {
                Motion.box(g, x + 3.0F - 3.0F * Math.min(1.0F, fill), 19.0F, x + 3.0F + 3.0F * Math.min(1.0F, fill), 22.0F, Motion.alpha(alpha, CYAN));
                Motion.glow(g, x + 3.0F, 20.5F, 7.0F, 6.0F, Motion.alpha(0.3F * alpha * fill, CYAN));
            }
        }
    }

    /** The implants carried, and a word on what to do. */
    private void tray(GuiGraphics g, long t, float shown) {
        List<Carried> tray = carried();
        float y = this.trayY();
        for (int n = 0; n < 7; n++) {
            float in = (t - 900L - Math.abs(n - 3) * 60L) / 380.0F;
            if (in <= 0.0F) {
                continue;
            }
            float alpha = Motion.smooth(in) * shown;
            float up = (1.0F - Motion.back(in)) * 16.0F;
            float x = this.trayX(n);
            Carried one = n < tray.size() ? tray.get(n) : null;
            boolean under = one != null && "tray".equals(this.over) && this.overImplant == one.implant;
            float on = one == null ? 0.0F : Mth.clamp(Motion.hover("tray." + one.implant, under || this.held == one), 0.0F, 1.2F);
            float shake = one == null ? 0.0F : Motion.spring("shake.tray" + one.implant, 0.0F, 0.0F, 900.0F, 16.0F);
            if (on > 0.02F) {
                Motion.glow(g, x, y, 22.0F, 22.0F, Motion.alpha(0.3F * alpha * Math.min(1.0F, on), CYAN));
            }
            this.hex(g, x + shake, y + up - 2.0F * on, 24, 1.0F + 0.06F * on, one == null ? 0xFF909090 : 0xFFFFFFFF, one == null ? 0x8C6A5446 : Motion.mix(COPPER, CYAN, Math.min(1.0F, on)),
                    one == null ? 0.7F * alpha : alpha);
            if (one == null || this.held != null && this.held.implant == one.implant && this.dragged && one.count == 1
                    || this.operation != null && this.operation.in && this.operation.implant == one.implant && one.count == 1) {
                continue;
            }
            float landed = Motion.spring("tray.in" + one.implant, 0.4F, 1.0F, 300.0F, 17.0F);
            this.icon(g, one.implant, x + shake, y + up - 2.0F * on, landed * alpha, 1.0F);
            if (one.count > 1) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 200.0F);
                String many = String.valueOf(one.count);
                g.drawString(this.font, many, Math.round(x + 9 - this.font.width(many)), Math.round(y + up + 2), Motion.alpha(alpha, 0xFFFFFF), true);
                g.pose().popPose();
            }
        }
        float in = Motion.smooth((t - 1200L) / 400.0F) * shown;
        long failed = Util.getMillis() - this.failedAt;
        Component say = failed < 2200L ? Component.translatable("cyber.otherside.clinic.failed") : this.operation != null ? Component.translatable("cyber.otherside.clinic.operating")
                : tray.isEmpty() ? Component.translatable("cyber.otherside.clinic.carry_none") : !cyber() ? Component.translatable("cyber.otherside.clinic.first")
                : Component.translatable("cyber.otherside.clinic.carry");
        int color = failed < 2200L ? RED : this.operation != null ? CYAN : tray.isEmpty() ? GREY : INK;
        float wide = this.font.width(say);
        Motion.across(g, this.cx - wide / 2.0F - 20.0F, this.h - 14.0F, this.cx, this.h - 2.0F, 0x08080A, Motion.alpha(0.7F * in, 0x08080A));
        Motion.across(g, this.cx, this.h - 14.0F, this.cx + wide / 2.0F + 20.0F, this.h - 2.0F, Motion.alpha(0.7F * in, 0x08080A), 0x08080A);
        this.text(g, say.getVisualOrderText(), this.cx - wide / 2.0F, this.h - 12.0F, Motion.alpha(in, color));
    }

    /** The implant on its way: from the tray to the body, or back. */
    private void flying(GuiGraphics g, float shown) {
        Operation op = this.operation;
        if (op == null) {
            return;
        }
        long now = Util.getMillis();
        Vector3f body = this.anchor(placeOf(op.implant.part));
        float p = op.in ? (now - op.at) / (float) REACH_MS : op.done ? (now - op.doneAt) / 520.0F : -1.0F;
        if (p < 0.0F || p >= 1.0F) {
            return;
        }
        float e = Motion.smooth(p);
        float ax = op.in ? op.fromX : body.x;
        float ay = op.in ? op.fromY : body.y;
        float bx = op.in ? body.x : this.cx;
        float by = op.in ? body.y : this.trayY();
        float x = Mth.lerp(e, ax, bx) + Mth.sin(e * Mth.PI) * 26.0F * placeOf(op.implant.part).side;
        float y = Mth.lerp(e, ay, by) - Mth.sin(e * Mth.PI) * 18.0F;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 250.0F);
        Motion.glow(g, x, y, 20.0F, 20.0F, Motion.alpha(0.4F * shown, CYAN));
        this.icon(g, op.implant, x, y, (1.0F + 0.35F * Mth.sin(e * Mth.PI)) * shown, 1.0F);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------------
    // The card
    // ---------------------------------------------------------------------

    /** Where the card is now (left, top, right, bottom), or null. */
    @Nullable
    private float[] cardAt;

    /** Whether the card lies over a part's frames or words: they step back meanwhile, so as not to be read half. */
    private boolean underCard(Place place) {
        if (this.cardAt == null || place == this.overPlace) {
            return false;
        }
        float x = this.bigX(place);
        float y = this.bigY(place);
        float x0 = place.side < 0 ? x - (this.narrow ? 20.0F : 120.0F) : x - 38.0F;
        float x1 = place.side < 0 ? x + 38.0F : x + (this.narrow ? 20.0F : 120.0F);
        return this.cardAt[0] < x1 && this.cardAt[2] > x0 && this.cardAt[1] < y + 21.0F && this.cardAt[3] > y - 21.0F;
    }

    private record Line(FormattedCharSequence text, int color) {
    }

    private void write(List<Line> card, Component text, int color, int wide) {
        for (FormattedCharSequence line : this.font.split(text, wide)) {
            card.add(new Line(line, color));
        }
    }

    /** What is under the mouse: its name, what it does, its energy, what it needs (red if missing) and what a click does. */
    private void card(GuiGraphics g, Player player, float shown) {
        if (this.over == null || this.over.equals("ray") || this.overPlace == null || this.operation != null || this.dragged) {
            this.cardOf = "";
            this.cardAt = null;
            return;
        }
        Place place = this.overPlace;
        Implant here = in(place.part);
        Implant implant = this.overImplant;
        if (implant == null && !this.overMark) {
            implant = here;
        }
        int wide = (int) Math.min(168.0F, this.w / 2.0F - (this.narrow ? 8.5F : 11.0F) * this.unit - 16.0F);
        List<Line> card = new ArrayList<>();
        int head = 0;
        if (this.overMark) {
            boolean accel = has(Implant.NEURAL_ACCELERATOR);
            this.write(card, Component.translatable("cyber.otherside.clinic.mark"), CYAN, wide);
            this.write(card, Component.translatable("cyber.otherside.spine_mark.desc"), 0xFFC4BCB6, wide);
            this.write(card, Component.translatable("cyber.otherside.clinic.need.accel"), accel ? 0xFF6FA8A4 : RED, wide);
            if (accel) {
                this.write(card, Component.translatable((mask() & Cyber.Sync.SPINE) != 0 ? "cyber.otherside.clinic.do.hide" : "cyber.otherside.clinic.do.show"), COPPER_LIGHT, wide);
            }
        } else if (implant == null) {
            this.write(card, Component.translatable("cyber.otherside.part." + place.part.key()), CYAN, wide);
            StringBuilder names = new StringBuilder();
            for (Implant option : options(place.part)) {
                names.append(names.isEmpty() ? "" : ", ").append(Component.translatable("item.otherside." + option.key()).getString());
            }
            this.write(card, Component.translatable("cyber.otherside.clinic.pick", names.toString()), 0xFFC4BCB6, wide);
        } else {
            boolean installed = has(implant);
            boolean carried = carried(implant) != null;
            this.write(card, Component.translatable("item.otherside." + implant.key()), CYAN, wide);
            this.write(card, Component.translatable("cyber.otherside.implant." + implant.key() + ".desc"), 0xFFC4BCB6, wide);
            this.write(card, switch (implant) {
                case NEURAL_ACCELERATOR -> Component.translatable("cyber.otherside.clinic.energy.accel", Cyber.ACCEL_TICKS / 20, Cyber.ACCEL_COOLDOWN / 20);
                case REBIRTH_CORE -> Component.translatable("cyber.otherside.clinic.energy.core", com.marco.otherside.cyber.Rebirth.WAIT / 1200);
                case SCANNER_EYE -> Component.translatable("cyber.otherside.clinic.energy.hold");
                default -> Component.translatable("cyber.otherside.clinic.energy.always");
            }, 0xFF74EEF0, wide);
            if (installed) {
                Component charge = chargeText(implant);
                if (charge != null) {
                    this.write(card, charge, charge(implant) < 0.999F ? AMBER : 0xFF5CF090, wide);
                }
                if (count() == 1) {
                    this.write(card, Component.translatable("cyber.otherside.clinic.last"), AMBER, wide);
                }
                if (this.noRoom(player, implant)) {
                    this.write(card, Component.translatable("cyber.otherside.clinic.full"), RED, wide);
                }
                if (this.over.equals("tray")) {
                    this.write(card, Component.translatable("cyber.otherside.already"), AMBER, wide);
                } else {
                    this.write(card, Component.translatable("cyber.otherside.clinic.do.remove"), COPPER_LIGHT, wide);
                }
            } else {
                this.write(card, Component.translatable("cyber.otherside.clinic.need.item"), carried ? 0xFF6FA8A4 : RED, wide);
                boolean ready = carried;
                if (implant == Implant.REBIRTH_CORE) {
                    this.write(card, Component.translatable("cyber.otherside.clinic.need.cyber"), cyber() ? 0xFF6FA8A4 : RED, wide);
                    ready &= cyber();
                }
                if (here != null) {
                    this.write(card, Component.translatable("cyber.otherside.clinic.swap", Component.translatable("item.otherside." + here.key())), AMBER, wide);
                }
                if (ready) {
                    this.write(card, Component.translatable("cyber.otherside.clinic.do.install"), COPPER_LIGHT, wide);
                }
            }
        }
        int cw = 0;
        for (Line line : card) {
            head += line == card.get(head) && line.color == CYAN ? 1 : 0; // (the lines of its name)
            cw = Math.max(cw, this.font.width(line.text));
        }
        cw += 12;
        int ch = card.size() * 10 + 11;
        String id = place.part + "/" + implant + this.overMark + this.over.equals("tray");
        if (!id.equals(this.cardOf)) {
            this.cardOf = id;
            Motion.set("card", 0.0F);
        }
        float in = Motion.ease("card", 0.0F, 1.0F, 14.0F);
        float x;
        float y;
        if (this.over.equals("tray")) {
            x = Mth.clamp(this.mx - cw / 2.0F, 4.0F, this.w - 4.0F - cw);
            y = this.trayY() - 16.0F - ch;
        } else {
            // under its own part or over it; if there is no room, across the body, which is never hidden
            float bx = this.bigX(place);
            float by = this.bigY(place);
            boolean out = (place.side < 0 ? bx : this.w - bx) - 28.0F >= cw;
            float inner = bx + place.side * (out ? 23.0F : -20.0F);
            x = place.side < 0 ? Math.max(4.0F, inner - cw) : Math.min(this.w - 4.0F - cw, inner);
            y = by + 27.0F;
            if (y + ch > this.h - 4.0F) {
                y = by - (this.narrow ? 33.0F : 27.0F) - ch;
                if (y < 4.0F) {
                    x = place.side < 0 ? this.w - 4.0F - cw : 4.0F;
                    y = Mth.clamp(by - ch / 2.0F, 31.0F, Math.max(31.0F, this.trayY() - 14.0F - ch));
                }
            }
        }
        y = Math.round(Mth.clamp(y, 3.0F, this.h - 3.0F - ch));
        x = Math.round(x);
        this.cardAt = new float[]{x, y, x + cw, y + ch};
        float alpha = in * shown;
        g.pose().pushPose();
        g.pose().translate(0.0F, (1.0F - in) * 5.0F, 300.0F);
        Motion.box(g, x + 1.0F, y + 2.0F, x + cw + 2.0F, y + ch + 2.0F, Motion.alpha(0.5F * alpha, 0x000000));
        Motion.box(g, x, y, x + cw, y + ch, Motion.alpha(0.97F * alpha, 0x0E1013));
        Motion.box(g, x + 1.0F, y + 1.0F, x + cw - 1.0F, y + 5.0F + head * 10.0F, Motion.alpha(0.9F * alpha, 0x191D21));
        int edge = Motion.alpha(0.85F * alpha, COPPER);
        Motion.box(g, x, y, x + cw, y + 1.0F, edge);
        Motion.box(g, x, y + ch - 1.0F, x + cw, y + ch, Motion.alpha(0.5F * alpha, COPPER));
        Motion.box(g, x, y, x + 1.0F, y + ch, edge);
        Motion.box(g, x + cw - 1.0F, y, x + cw, y + ch, Motion.alpha(0.5F * alpha, COPPER));
        Motion.runner(g, x, y, cw, ch, Motion.time() * 0.25F, 46.0F, CYAN & 0xFFFFFF, 0.9F * alpha);
        float ty = y + 4.0F;
        for (int n = 0; n < card.size(); n++) {
            this.text(g, card.get(n).text, x + 6.0F, ty, Motion.alpha(alpha, card.get(n).color));
            ty += n == head - 1 ? 13.0F : 10.0F;
        }
        g.pose().popPose();
    }

    private boolean noRoom(Player player, Implant implant) {
        return player.getInventory().getFreeSlot() < 0 && player.getInventory().getSlotWithRemainingSpace(new ItemStack(Cyber.item(implant))) < 0;
    }

    // ---------------------------------------------------------------------
    // The operation
    // ---------------------------------------------------------------------

    /** Each frame of an operation: the server asked when the claws are there, sparks while they work, and its end. */
    private void work(Minecraft mc) {
        long now = Util.getMillis();
        if (this.holding != null && this.operation == null && now - this.holdAt >= HOLD_MS) {
            Implant implant = in(this.holding.part);
            this.holding = null;
            if (implant != null) {
                this.begin(new Operation(implant, false, implant.ordinal()), 0.0F, 0.0F);
            }
        }
        Operation op = this.operation;
        if (op == null) {
            return;
        }
        long since = now - op.at;
        Place place = placeOf(op.implant.part);
        Vector3f body = this.anchor(place);
        if (!op.asked && since >= REACH_MS) {
            op.asked = true;
            PacketDistributor.sendToServer(new Cyber.Action(op.in ? Cyber.Action.INSTALL : Cyber.Action.REMOVE, op.slot, this.table));
            this.sound(SoundEvents.SMITHING_TABLE_USE, 1.5F, 0.5F);
            Motion.ripple(body.x * this.k, body.y * this.k, 0xFFE2A0, 30.0F);
        }
        if (op.asked && !op.done && has(op.implant) == op.in) {
            op.done = true;
            op.doneAt = now;
            Motion.kick("place." + place.part, 9.0F);
            Motion.burst(this.bigX(place) * this.k, this.bigY(place) * this.k, op.in ? 0x74EEF0 : 0xC98A52, 16, 90.0F);
            Motion.ripple(this.bigX(place) * this.k, this.bigY(place) * this.k, op.in ? 0x74EEF0 : 0xC98A52, 34.0F);
            if (op.in) {
                Motion.set("big." + op.implant, 0.3F);
                this.sound(SoundEvents.BEACON_POWER_SELECT, 1.7F, 0.35F);
            }
        }
        if (op.asked && since < WORK_MS && now - op.sparkAt > 55L) {
            op.sparkAt = now;
            int s = mc.level != null && mc.level.random.nextBoolean() ? 1 : -1;
            boolean pair = place.part == Implant.Part.ARMS || place.part == Implant.Part.LEGS;
            float x = pair ? this.cx + s * Math.abs(body.x - this.cx) : body.x + s * 2.0F * this.unit;
            Motion.burst(x * this.k, body.y * this.k, s > 0 ? 0xFFD890 : 0x9CF4FF, 4, 110.0F);
        }
        if (since >= WORK_MS && op.done) {
            this.operation = null;
        } else if (since >= WORK_MS + 1500L) {
            this.operation = null;
            this.failedAt = now;
            Motion.kick("shake." + place.part, 160.0F);
            this.sound(SoundEvents.DISPENSER_FAIL, 0.8F, 0.6F);
        }
    }

    private void begin(Operation op, float fromX, float fromY) {
        op.fromX = fromX;
        op.fromY = fromY;
        this.operation = op;
        this.failedAt = 0L;
        this.sound(SoundEvents.PISTON_EXTEND, 1.6F, 0.35F);
    }

    /** Puts in one of the implants carried, if it can be: else its frame shakes its head. */
    private void install(Implant implant, float fromX, float fromY) {
        Carried one = carried(implant);
        if (this.operation != null) {
            return;
        }
        if (one == null || has(implant) || implant == Implant.REBIRTH_CORE && !cyber()) {
            this.no(implant);
            return;
        }
        this.begin(new Operation(implant, true, one.slot), fromX, fromY);
    }

    private void no(Implant implant) {
        Motion.kick("shake.tray" + implant, 150.0F);
        Motion.kick("shake.cell" + implant.part + options(implant.part).indexOf(implant), 150.0F);
        this.sound(SoundEvents.DISPENSER_FAIL, 1.2F, 0.5F);
    }

    private void sound(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    // ---------------------------------------------------------------------
    // The mouse and the keys
    // ---------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || this.closingAt != 0L) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        this.look((float) mouseX / this.k, (float) mouseY / this.k, Util.getMillis() - this.openedAt);
        if (this.over == null) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        switch (this.over) {
            case "ray" -> {
                xray = !xray;
                this.rayAt = Util.getMillis();
                this.sound(SoundEvents.UI_BUTTON_CLICK.value(), xray ? 1.7F : 1.3F, 0.35F);
            }
            case "tray" -> {
                this.held = carried(this.overImplant);
                this.dragged = false;
                this.heldX = this.mx;
                this.heldY = this.my;
            }
            case "cell" -> {
                if (this.overMark) {
                    if (has(Implant.NEURAL_ACCELERATOR)) {
                        boolean show = (mask() & Cyber.Sync.SPINE) == 0;
                        PacketDistributor.sendToServer(new Cyber.Action(Cyber.Action.SPINE_MARK, show ? 1 : 0, this.table));
                        Motion.burst(this.cellX(this.overPlace) * this.k, this.cellY(this.overPlace, 1) * this.k, 0x5CF090, 8, 70.0F);
                        this.sound(SoundEvents.UI_BUTTON_CLICK.value(), show ? 1.6F : 1.2F, 0.4F);
                    } else {
                        Motion.kick("shake.cell" + Implant.Part.NERVES + 1, 150.0F);
                        this.sound(SoundEvents.DISPENSER_FAIL, 1.2F, 0.5F);
                    }
                } else if (has(this.overImplant)) {
                    this.hold(this.overPlace);
                } else {
                    this.install(this.overImplant, this.cellX(this.overPlace), this.cellY(this.overPlace, options(this.overPlace.part).indexOf(this.overImplant)));
                }
            }
            default -> {
                if (in(this.overPlace.part) != null) {
                    this.hold(this.overPlace);
                } else { // the only one carried that fits goes in by a click on its place too
                    Carried fits = null;
                    for (Implant option : options(this.overPlace.part)) {
                        fits = fits == null ? carried(option) : fits;
                    }
                    if (fits != null) {
                        int n = carried().indexOf(fits);
                        this.install(fits.implant, this.trayX(Math.max(0, n)), this.trayY());
                    } else if (this.operation == null) {
                        Motion.kick("shake." + this.overPlace.part, 110.0F);
                        this.sound(SoundEvents.DISPENSER_FAIL, 1.4F, 0.35F);
                    }
                }
            }
        }
        return true;
    }

    private void hold(Place place) {
        if (this.operation == null) {
            this.holding = place;
            this.holdAt = Util.getMillis();
            this.sound(SoundEvents.PISTON_EXTEND, 1.9F, 0.2F);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.held != null && button == 0) {
            float dx = (float) mouseX / this.k - this.heldX;
            float dy = (float) mouseY / this.k - this.heldY;
            this.dragged |= dx * dx + dy * dy > 16.0F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.holding = null;
            Carried one = this.held;
            boolean moved = this.dragged;
            this.held = null;
            this.dragged = false;
            if (one != null) {
                float x = (float) mouseX / this.k;
                float y = (float) mouseY / this.k;
                this.look(x, y, Util.getMillis() - this.openedAt);
                // anywhere on the body or at its own place; let go elsewhere, it stays where it was
                if (!moved || "body".equals(this.over) || this.overPlace != null && this.overPlace.part == one.implant.part) {
                    this.install(one.implant, moved ? x : this.trayX(Math.max(0, carried().indexOf(one))), moved ? y : this.trayY());
                }
                return true;
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (Minecraft.getInstance().options.keyInventory.isActiveAndMatches(InputConstants.getKey(key, scan))) {
            this.onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
