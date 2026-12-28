package com.marco.otherside.client.magic;

import com.marco.otherside.magic.Bestiary;
import com.marco.otherside.magic.Morph;
import com.mojang.blaze3d.platform.InputConstants;
import com.marco.otherside.client.gui.Motion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Shapeshift menu, opened by holding V with Shapeshift chosen: the creatures the player has defeated (bosses left
 * out) on a ring around the middle, each turning slowly, the one pointed at raised and named. Letting go of V (or
 * clicking) over a creature becomes it at once ({@link Morph.Become}); over the middle it turns back (when in a shape)
 * or does nothing. The middle also shows the shape's time left and what it costs.
 */
public class MorphMenuScreen extends Screen {

    private static final int GREEN = 0xFF5FE87A;
    private static final int GREEN_LIGHT = 0xFFB8FFC8;
    /** The middle's radius and the ring's (GUI pixels, at most). */
    private static final int CENTER = 30;
    private static final int RING = 92;

    private final List<ResourceLocation> forms = new ArrayList<>();
    private final Map<ResourceLocation, LivingEntity> models = new HashMap<>();
    /** Ticks since it opened (it opens out). */
    private int age;
    private boolean done;
    /** Where the beam points (radians from the top). */
    private float beam;
    /** Chooses when V is let go (false: only by clicking, for the demo). */
    private final boolean held;

    public MorphMenuScreen() {
        this(true);
    }

    public MorphMenuScreen(boolean held) {
        super(Component.translatable("screen.otherside.morph.title"));
        this.held = held;
    }

    @Override
    protected void init() {
        this.forms.clear();
        if (this.minecraft != null && this.minecraft.level != null) {
            for (Map.Entry<ResourceLocation, Integer> entry : Bestiary.client.entrySet()) {
                if (entry.getValue() > 0 && Morph.canBecome(this.minecraft.level, entry.getKey())) {
                    this.forms.add(entry.getKey());
                }
            }
        }
        this.forms.sort((a, b) -> name(a).compareToIgnoreCase(name(b)));
    }

    private static String name(ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.get(id).getDescription().getString();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // the world stays in sight, only dimmed
        float in = Motion.smooth(this.open(partialTick));
        g.fillGradient(0, 0, this.width, this.height, Motion.alpha(0.38F * in, 0x000000), Motion.alpha(0.56F * in, 0x000000));
        Motion.glow(g, this.width / 2.0F, this.middle(), this.ring() * 1.9F, this.ring() * 1.9F, Motion.alpha(0.22F * in, 0x2FA84A));
        Motion.motes(g, 0, 0, this.width, this.height, 40, 12.0F, mouseX, mouseY, 0.5F * in, 0x7FF09A, 0xC8FFD0);
    }

    private int ring() {
        // room above for the title, and below for the name of what is pointed at and three lines
        return Math.max(30, Math.min(RING, Math.min(this.width / 2 - 40, (this.height - 112) / 2)));
    }

    /** The middle of the ring, a little above that of the window. */
    private int middle() {
        return this.height / 2 - 16;
    }

    /** Half the side of a creature's place: smaller when there are too many for the ring. */
    private float place() {
        return Mth.clamp(Mth.PI * this.ring() / Math.max(1, this.forms.size()) - 1.5F, 9.0F, 20.0F);
    }

    private float open(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / 5.0F, 0.0F, 1.0F);
        return 1.0F - (1.0F - t) * (1.0F - t);
    }

    /** Where creature {@code i} sits (its centre), opened out by {@code open}. */
    private float[] slot(int i, float open) {
        double angle = -Math.PI / 2.0D + Math.PI * 2.0D * i / Math.max(1, this.forms.size());
        float r = this.ring() * open;
        return new float[]{this.width / 2.0F + (float) Math.cos(angle) * r, this.middle() + (float) Math.sin(angle) * r};
    }

    /** The creature pointed at (-1: the middle). */
    private int pointed(double mouseX, double mouseY) {
        double dx = mouseX - this.width / 2.0D;
        double dy = mouseY - this.middle();
        if (this.forms.isEmpty() || dx * dx + dy * dy < CENTER * CENTER) {
            return -1;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        int n = this.forms.size();
        return Math.floorMod((int) Math.round(angle / (Math.PI * 2.0D) * n), n);
    }

    @Nullable
    private LivingEntity model(ResourceLocation id) {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        return this.models.computeIfAbsent(id, key -> BuiltInRegistries.ENTITY_TYPE.get(key).create(this.minecraft.level) instanceof LivingEntity living
                ? living : null);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        float open = this.open(partialTick);
        int cx = this.width / 2;
        int cy = this.middle();
        int hit = this.pointed(mouseX, mouseY);
        boolean morphed = this.minecraft.player != null && Morph.isMorphed(this.minecraft.player);

        // the ring
        int ring = Math.round(this.ring() * open);
        Motion.ring(g, cx, cy, ring, 2.0F, 0x805FE87A);
        for (int i = 0; i < 3; i++) { // lights running round it, each with its trail
            for (int k = 0; k < 14; k++) {
                float a = Motion.time() * 0.8F + i * Mth.TWO_PI / 3.0F - k * 0.035F;
                float size = 5.0F - k * 0.3F;
                Motion.glow(g, cx + Mth.cos(a) * ring, cy + Mth.sin(a) * ring, size, size, Motion.alpha(0.6F * (1.0F - k / 14.0F), 0xB8FFC8));
            }
        }
        // the beam from the middle to what is pointed at, following it round
        float point = Motion.hover("morph.point", hit >= 0);
        if (hit >= 0) {
            float to = (float) (Math.PI * 2.0D * hit / Math.max(1, this.forms.size()));
            float from = this.beam;
            this.beam = from + Mth.wrapDegrees((to - from) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * (1.0F - (float) Math.exp(-16.0F * Motion.dt()));
        }
        if (point > 0.02F) {
            float a = this.beam - Mth.HALF_PI;
            Motion.line(g, cx + Mth.cos(a) * CENTER, cy + Mth.sin(a) * CENTER, cx + Mth.cos(a) * ring, cy + Mth.sin(a) * ring, 3.0F,
                    0x005FE87A, Motion.alpha(0.6F * point, 0xB8FFC8));
        }
        g.drawCenteredString(this.font, this.title, cx, Math.max(4, cy - ring - 40), GREEN);

        // the creatures
        float place = this.place();
        for (int n = 0; n < this.forms.size() + (hit >= 0 ? 1 : 0); n++) {
            if (n == hit) {
                continue;
            }
            int i = n == this.forms.size() ? hit : n; // the one pointed at comes last, over the others
            ResourceLocation id = this.forms.get(i);
            float[] at;
            boolean over = i == hit;
            boolean current = id.equals(this.minecraft.player == null ? null : Morph.formOf(this.minecraft.player));
            // each opens a moment after the one before it, and grows on a spring under the mouse
            float lit = Motion.hover("morph." + i, over);
            float in = Motion.back((this.age + partialTick - i * 0.35F) / 6.0F);
            if (in <= 0.05F) {
                continue;
            }
            at = this.slot(i, open * in);
            int half = Math.round(place * (1.0F + 0.25F * lit) * Math.min(1.0F, in));
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, over ? 150.0F : 0.0F);
            int x0 = Math.round(at[0]) - half;
            int y0 = Math.round(at[1]) - half;
            if (lit > 0.02F) {
                Motion.glow(g, at[0], at[1], half * 1.8F, half * 1.8F, Motion.alpha(0.4F * lit, 0x5FE87A));
            }
            g.fill(x0, y0, x0 + half * 2, y0 + half * 2, Motion.mix(0xC0101A14, 0xD0163A20, lit));
            g.renderOutline(x0, y0, half * 2, half * 2, Motion.mix(current ? GREEN : 0x805FE87A, GREEN_LIGHT, lit));
            if (current) {
                Motion.runner(g, x0, y0, half * 2, half * 2, Motion.time() * 0.4F, 40.0F, 0xFFFFFF, 0.9F);
            }
            LivingEntity model = this.model(id);
            if (model != null) {
                int scale = (int) Math.max(4, Math.min(half * 0.9F, half * 1.4F / Math.max(model.getBbHeight(), model.getBbWidth())));
                // turning slowly
                float turn = (this.age + partialTick) * 3.0F + i * 40.0F;
                float lookX = x0 + half + Mth.sin(turn * Mth.DEG_TO_RAD) * 40.0F;
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x0 + 1, y0 + 1, x0 + half * 2 - 1, y0 + half * 2 - 1, scale, 0.0625F, lookX, y0 + half,
                        model);
            }
            if (over) {
                int w = this.font.width(name(id)) / 2 + 4;
                g.pose().translate(0.0F, 0.0F, 150.0F); // over the creatures beside it
                g.fill(Math.round(at[0]) - w, y0 + half * 2 + 1, Math.round(at[0]) + w, y0 + half * 2 + 13, 0xE0101A14);
                g.drawCenteredString(this.font, name(id), Math.round(at[0]), y0 + half * 2 + 3, GREEN_LIGHT);
            }
            g.pose().popPose();
        }

        // the middle
        g.fill(cx - CENTER, cy - 10, cx + CENTER, cy + 10, hit < 0 ? 0xD0163A20 : 0xA0101A14);
        g.renderOutline(cx - CENTER, cy - 10, CENTER * 2, 20, hit < 0 ? GREEN_LIGHT : 0x805FE87A);
        Component middle = Component.translatable(morphed ? "screen.otherside.morph.back" : "screen.otherside.morph.cancel");
        g.pose().pushPose();
        g.pose().translate(cx, cy - 3, 0.0F);
        float fit = Math.min(1.0F, (CENTER * 2 - 6) / (float) Math.max(1, this.font.width(middle)));
        g.pose().scale(fit, fit, 1.0F);
        g.drawCenteredString(this.font, middle, 0, 0, hit < 0 ? GREEN_LIGHT : 0xFFB0C8B8);
        g.pose().popPose();

        // what it costs, what is left, how it works
        int y = Math.min(this.height - (morphed ? 34 : 24), cy + this.ring() + 40);
        if (morphed) {
            g.drawCenteredString(this.font, Component.translatable("screen.otherside.morph.left", Morph.clientLeft / 20), cx, y, GREEN);
            y += 11;
        }
        g.drawCenteredString(this.font, Component.translatable("screen.otherside.morph.drain", (int) Morph.DRAIN), cx, y, 0xFF8FD8FF);
        y += 11;
        if (this.minecraft.player != null && !Morph.hasNecklace(this.minecraft.player)) {
            g.drawCenteredString(this.font, Component.translatable("screen.otherside.morph.necklace"), cx, y, 0xFFFF8A8A);
        } else {
            g.drawCenteredString(this.font, Component.translatable(this.forms.isEmpty() ? "screen.otherside.morph.none" : "screen.otherside.morph.hint"),
                    cx, y, 0xFFA8B8B0);
        }
    }

    @Override
    public void tick() {
        this.age++;
        // letting go of V chooses
        var key = MagicClient.CAST_KEY.getKey();
        long window = this.minecraft.getWindow().getWindow();
        boolean down = key.getType() == InputConstants.Type.KEYSYM ? InputConstants.isKeyDown(window, key.getValue())
                : key.getType() == InputConstants.Type.MOUSE && org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, key.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        if (this.held && !down && this.age > 1) {
            double scale = this.minecraft.getWindow().getGuiScale();
            this.choose(this.pointed(this.minecraft.mouseHandler.xpos() / scale, this.minecraft.mouseHandler.ypos() / scale));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.choose(this.pointed(mouseX, mouseY));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Becomes creature {@code i} (or, for -1, turns back if in a shape) and closes. */
    private void choose(int i) {
        if (this.done) {
            return;
        }
        this.done = true;
        boolean morphed = this.minecraft.player != null && Morph.isMorphed(this.minecraft.player);
        if (i >= 0 && i < this.forms.size()) {
            float[] at = this.slot(i, 1.0F);
            Motion.burst(at[0], at[1], 0x7FF09A, 24, 120.0F);
            PacketDistributor.sendToServer(new Morph.Become(this.forms.get(i).toString()));
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3F));
        } else if (morphed) {
            PacketDistributor.sendToServer(new Morph.Become(""));
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F));
        }
        this.onClose();
    }

    /** Development aid (the demo): becomes creature {@code i} as if picked. */
    public void pick(int i) {
        this.choose(i);
    }

    /** Development aid (the demo): the creatures on the ring. */
    public List<ResourceLocation> forms() {
        return this.forms;
    }
}
