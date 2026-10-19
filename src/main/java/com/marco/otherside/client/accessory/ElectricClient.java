package com.marco.otherside.client.accessory;

import com.marco.otherside.OtherSide;
import com.marco.otherside.accessory.AccessoryPayloads;
import com.marco.otherside.accessory.Accessories;
import com.marco.otherside.accessory.ElectricForm;
import com.marco.otherside.energy.BatteryPackItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

/**
 * The Energy Form on the client ({@link ElectricForm}):
 * <ul>
 *   <li>the back key (G, shared with the tentacle pack) asks for it with a Battery Pack worn;</li>
 *   <li>the local player's flight is held at {@link ElectricForm#MAX_HEIGHT} above the ground;</li>
 *   <li>around every player in the form: electric sparks, small arcs of lightning jumping from the body (redrawn every
 *       two ticks, a few reaching down to the ground), a crackle now and then and a soft hum;</li>
 *   <li>the HUD: the pack's charge left of the hotbar (a bolt and a bar) while it is worn, and a flickering electric
 *       glow around the edges of the screen while in the form.</li>
 * </ul>
 * The glow over the player's body is {@link com.marco.otherside.client.renderer.ElectricAuraLayer}. In the Electric Ball
 * (a level 2 pack) the body and the hand are not drawn: in their place a ball of light, layered from a wide faint glow
 * to a white core, wrapped in arcs that crackle over it, with arcs leaping to the creatures it shocks.
 */
public final class ElectricClient {

    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "battery_hud");
    private static final Int2ObjectMap<Hum> HUMS = new Int2ObjectOpenHashMap<>();

    private ElectricClient() {
    }

    /** The back key, with a Battery Pack on the back: into / out of the Energy Form. */
    public static void onBackKey(LocalPlayer player) {
        if (!Accessories.hasBatteryPack(player) || player.isSpectator()) {
            return;
        }
        boolean on = !ElectricForm.isElectric(player);
        if (on && !ElectricForm.canStart(player)) {
            player.displayClientMessage(Component.translatable("message.otherside.energy_form.empty").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Accessories.setElectric(player, on);
        PacketDistributor.sendToServer(new AccessoryPayloads.Electric(on));
    }

    /** Before the local player moves: no higher than {@link ElectricForm#MAX_HEIGHT} above the ground while flying. */
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !ElectricForm.isElectric(player) || !player.getAbilities().flying) {
            return;
        }
        double height = ElectricForm.heightAboveGround(player, (int) ElectricForm.MAX_HEIGHT + 3);
        Vec3 motion = player.getDeltaMovement();
        if (height > ElectricForm.MAX_HEIGHT + 0.25D) {
            player.setDeltaMovement(motion.x, Math.min(motion.y, -0.25D), motion.z);
        } else if (height >= ElectricForm.MAX_HEIGHT && motion.y > 0.0D) {
            player.setDeltaMovement(motion.x, 0.0D, motion.z);
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        RandomSource random = level.random;
        for (Player player : level.players()) {
            boolean on = ElectricForm.isElectric(player) && !player.isSpectator() && player.distanceToSqr(mc.player) < 64.0D * 64.0D;
            Hum hum = HUMS.get(player.getId());
            if (on && (hum == null || hum.isStopped())) {
                hum = new Hum(player);
                HUMS.put(player.getId(), hum);
                mc.getSoundManager().play(hum);
            }
            if (!on) {
                continue;
            }
            // sparks all over the body (in one's own first-person view: below the eyes and off to the sides)
            boolean self = player == mc.player && mc.options.getCameraType().isFirstPerson();
            int sparks = ElectricForm.isBall(player) ? 6 : 3;
            for (int i = 0; i < sparks; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double reach = self ? 0.7D + random.nextDouble() * 0.4D : random.nextDouble() * (player.getBbWidth() * 0.5D + 0.3D);
                double x = player.getX() + Math.cos(angle) * reach;
                double y = player.getY() + random.nextDouble() * (self ? 1.0D : player.getBbHeight());
                double z = player.getZ() + Math.sin(angle) * reach;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, (random.nextDouble() - 0.5D) * 0.4D, (random.nextDouble() - 0.3D) * 0.3D,
                        (random.nextDouble() - 0.5D) * 0.4D);
            }
            if (!self && random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.END_ROD, player.getX() + (random.nextDouble() - 0.5D), player.getY() + random.nextDouble() * 2.0D,
                        player.getZ() + (random.nextDouble() - 0.5D), 0.0D, 0.02D, 0.0D);
            }
            if (random.nextInt(25) == 0) {
                level.playLocalSound(player.getX(), player.getY() + 1.0D, player.getZ(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS,
                        0.35F, 1.6F + random.nextFloat() * 0.4F, false);
            }
        }
        HUMS.int2ObjectEntrySet().removeIf(e -> e.getValue().isStopped());
    }

    /** The form's hum, following its player and stopping with the form. */
    private static final class Hum extends AbstractTickableSoundInstance {
        private final Player player;

        Hum(Player player) {
            super(SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, RandomSource.create());
            this.player = player;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.45F;
            this.pitch = 1.9F;
            this.x = player.getX();
            this.y = player.getY() + 1.0D;
            this.z = player.getZ();
        }

        @Override
        public void tick() {
            if (this.player.isRemoved() || !ElectricForm.isElectric(this.player)) {
                this.stop();
                return;
            }
            this.x = this.player.getX();
            this.y = this.player.getY() + 1.0D;
            this.z = this.player.getZ();
        }
    }

    // ---------------------------------------------------------------------
    // Arcs
    // ---------------------------------------------------------------------

    /** The Electric Ball hides the body (its ball is drawn instead). */
    public static void onRenderPlayer(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
        if (ElectricForm.isBall(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** ...and the hand in first person. */
    public static void onRenderHand(net.neoforged.neoforge.client.event.RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && ElectricForm.isBall(mc.player)) {
            event.setCanceled(true);
        }
    }

    /** Small arcs of lightning jumping from the body of every player in the form (and a few down to the ground). */
    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drawn = false;
        for (Player player : mc.level.players()) {
            if (!ElectricForm.isElectric(player) || player.isSpectator() || player.isInvisible()) {
                continue;
            }
            boolean self = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 at = player.getPosition(partialTick);
            // redrawn every 2 ticks: a new random set
            RandomSource random = RandomSource.create(player.getId() * 341873128712L + mc.level.getGameTime() / 2);
            VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
            if (ElectricForm.isBall(player)) {
                if (!self) {
                    ball(buffer, pose, camera, at.add(0.0D, BALL_HEIGHT, 0.0D), player, partialTick, random);
                }
                drawn = true;
                continue;
            }
            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
            Matrix4f matrix = pose.last().pose();
            Vec3 eye = camera.subtract(at);
            int arcs = self ? 2 : 4;
            for (int a = 0; a < arcs; a++) {
                boolean ground = a == 0;
                Vec3 start = new Vec3((random.nextDouble() - 0.5D) * 0.6D, ground ? 0.2D : 0.3D + random.nextDouble() * 1.4D,
                        (random.nextDouble() - 0.5D) * 0.6D);
                if (self && start.y > 1.0D) {
                    start = new Vec3(start.x, 0.4D, start.z); // in first person, below the view
                }
                Vec3 dir = ground ? new Vec3(random.nextDouble() - 0.5D, -0.6D, random.nextDouble() - 0.5D)
                        : new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D, random.nextDouble() - 0.5D);
                dir = dir.normalize().scale(0.6D + random.nextDouble() * 0.9D);
                arc(buffer, matrix, eye, start, start.add(dir), random);
            }
            pose.popPose();
            drawn = true;
        }
        if (drawn) {
            buffers.endBatch(RenderType.lightning());
        }
    }

    /** How high above the feet the Electric Ball floats, and its size. */
    private static final double BALL_HEIGHT = 0.9D;
    private static final double BALL_SIZE = 0.6D;

    /**
     * The Electric Ball at {@code center}: glowing discs facing the camera (wide and faint to small and white, pulsing),
     * arcs crackling over its surface, and, just after each shock, arcs leaping to the creatures within reach.
     */
    private static void ball(VertexConsumer buffer, PoseStack pose, Vec3 camera, Vec3 center, Player player, float partialTick, RandomSource random) {
        pose.pushPose();
        pose.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        Matrix4f matrix = pose.last().pose();
        Vec3 view = center.subtract(camera).normalize();
        Vec3 right = view.cross(new Vec3(0.0D, 1.0D, 0.0D));
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 up = right.cross(view).normalize();
        float time = player.tickCount + partialTick;
        float pulse = 1.0F + 0.08F * Mth.sin(time * 0.9F);
        disc(buffer, matrix, right, up, BALL_SIZE * 1.35D * pulse, 0.2F, 0.45F, 1.0F, 0.18F);
        disc(buffer, matrix, right, up, BALL_SIZE * pulse, 0.35F, 0.7F, 1.0F, 0.35F);
        disc(buffer, matrix, right, up, BALL_SIZE * 0.7D * pulse, 0.6F, 0.9F, 1.0F, 0.7F);
        disc(buffer, matrix, right, up, BALL_SIZE * 0.45D, 0.95F, 1.0F, 1.0F, 1.0F);
        disc(buffer, matrix, right, up, BALL_SIZE * 0.25D, 1.0F, 1.0F, 1.0F, 1.0F);
        Vec3 eye = camera.subtract(center);
        // arcs over the surface
        for (int i = 0; i < 7; i++) {
            Vec3 a = randomOnSphere(random).scale(BALL_SIZE * 0.9D);
            Vec3 b = randomOnSphere(random).scale(BALL_SIZE * (0.9D + random.nextDouble() * 0.5D));
            arc(buffer, matrix, eye, a, b, random);
        }
        // just after a shock: arcs to what it hit
        if ((player.level().getGameTime() % ElectricForm.SHOCK_EVERY) < 3) {
            for (var victim : player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(ElectricForm.BALL_RADIUS),
                    e -> e != player && e.isAlive() && e.getBoundingBox().distanceToSqr(center) <= ElectricForm.BALL_RADIUS * ElectricForm.BALL_RADIUS
                            && ElectricForm.shocks(player, e))) {
                Vec3 to = victim.getPosition(partialTick).add(0.0D, victim.getBbHeight() * 0.5D, 0.0D).subtract(center);
                arc(buffer, matrix, eye, to.normalize().scale(BALL_SIZE * 0.8D), to, random);
            }
        }
        pose.popPose();
    }

    private static Vec3 randomOnSphere(RandomSource random) {
        double z = random.nextDouble() * 2.0D - 1.0D;
        double a = random.nextDouble() * Math.PI * 2.0D;
        double r = Math.sqrt(1.0D - z * z);
        return new Vec3(r * Math.cos(a), z, r * Math.sin(a));
    }

    /** A flat disc facing the camera (quads fanned from the middle), radius {@code size}. */
    private static void disc(VertexConsumer buffer, Matrix4f matrix, Vec3 right, Vec3 up, double size, float r, float g, float b, float a) {
        int sides = 18;
        Vec3 prev = right.scale(size);
        for (int i = 1; i <= sides; i++) {
            double angle = Math.PI * 2.0D * i / sides;
            Vec3 next = right.scale(Math.cos(angle) * size).add(up.scale(Math.sin(angle) * size));
            vertex(buffer, matrix, Vec3.ZERO, r, g, b, a);
            vertex(buffer, matrix, prev, r, g, b, a * 0.35F);
            vertex(buffer, matrix, next, r, g, b, a * 0.35F);
            vertex(buffer, matrix, Vec3.ZERO, r, g, b, a);
            prev = next;
        }
    }

    /** A jagged arc from {@code from} to {@code to}: a wide faint glow and a thin bright core. */
    private static void arc(VertexConsumer buffer, Matrix4f matrix, Vec3 eye, Vec3 from, Vec3 to, RandomSource random) {
        int segments = 6;
        Vec3[] points = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            Vec3 p = from.lerp(to, i / (double) segments);
            if (i > 0 && i < segments) {
                p = p.add((random.nextDouble() - 0.5D) * 0.25D, (random.nextDouble() - 0.5D) * 0.25D, (random.nextDouble() - 0.5D) * 0.25D);
            }
            points[i] = p;
        }
        for (int i = 0; i < segments; i++) {
            quad(buffer, matrix, eye, points[i], points[i + 1], 0.05F, 0.3F, 0.6F, 1.0F, 0.45F);
            quad(buffer, matrix, eye, points[i], points[i + 1], 0.015F, 0.85F, 0.97F, 1.0F, 0.95F);
        }
    }

    /** A flat strip from {@code a} to {@code b}, {@code width} wide, turned to face the camera. */
    private static void quad(VertexConsumer buffer, Matrix4f matrix, Vec3 eye, Vec3 a, Vec3 b, float width, float r, float g, float bl, float alpha) {
        Vec3 along = b.subtract(a);
        Vec3 side = along.cross(eye.subtract(a.add(b).scale(0.5D)));
        if (side.lengthSqr() < 1.0E-8D) {
            return;
        }
        side = side.normalize().scale(width);
        vertex(buffer, matrix, a.subtract(side), r, g, bl, alpha);
        vertex(buffer, matrix, a.add(side), r, g, bl, alpha);
        vertex(buffer, matrix, b.add(side), r, g, bl, alpha);
        vertex(buffer, matrix, b.subtract(side), r, g, bl, alpha);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3 p, float r, float g, float b, float a) {
        buffer.addVertex(matrix, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }

    // ---------------------------------------------------------------------
    // HUD
    // ---------------------------------------------------------------------

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator() || !Accessories.hasBatteryPack(player)) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        boolean electric = ElectricForm.isElectric(player);
        if (electric) {
            // a flickering electric glow around the edges
            float flicker = 0.6F + 0.4F * Mth.sin((player.tickCount + delta.getGameTimeDeltaPartialTick(true)) * 1.7F) * Mth.sin(player.tickCount * 0.37F);
            for (int i = 0; i < 14; i++) {
                int alpha = (int) (70.0F * flicker * (1.0F - i / 14.0F));
                int c = alpha << 24 | 0x5FD8FF;
                g.fill(i, i, w - i, i + 1, c);
                g.fill(i, h - i - 1, w - i, h - i, c);
                g.fill(i, i + 1, i + 1, h - i - 1, c);
                g.fill(w - i - 1, i + 1, w - i, h - i - 1, c);
            }
        }
        ItemStack pack = ElectricForm.pack(player);
        float fill = (float) BatteryPackItem.charge(pack) / BatteryPackItem.CAPACITY;
        boolean offhandLeft = player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty();
        int barW = 44;
        int x = w / 2 - 91 - 8 - (barW + 12) - (offhandLeft ? 29 : 0);
        int y = h - 16;
        if (x < 2) {
            return;
        }
        int bolt = electric && player.tickCount % 6 < 3 ? 0xFFFFFFFF : 0xFFFFD83A;
        // a little bolt
        g.fill(x + 4, y - 3, x + 7, y - 2, bolt);
        g.fill(x + 3, y - 2, x + 6, y, bolt);
        g.fill(x + 2, y, x + 8, y + 1, bolt);
        g.fill(x + 4, y + 1, x + 7, y + 3, bolt);
        g.fill(x + 3, y + 3, x + 5, y + 5, bolt);
        int bx = x + 12;
        g.fill(bx - 1, y - 1, bx + barW + 1, y + 6, 0xE0000000);
        g.fill(bx, y, bx + barW, y + 5, 0xFF2A2236);
        int fw = Math.round(barW * fill);
        if (fw > 0) {
            int color = electric ? 0xFF5FE8FF : 0xFFF0C828;
            g.fill(bx, y, bx + fw, y + 5, color);
            g.fill(bx, y, bx + fw, y + 1, electric ? 0xFFC8FAFF : 0xFFFFF0A0);
        }
        String text = Math.round(fill * 100.0F) + "%";
        g.pose().pushPose();
        g.pose().translate(bx + barW / 2.0F - mc.font.width(text) * 0.375F, y - 8.5F, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(mc.font, text, 0, 0, electric ? 0xFFA8F4FF : 0xFFFFE9A8, true);
        g.pose().popPose();
    }
}
