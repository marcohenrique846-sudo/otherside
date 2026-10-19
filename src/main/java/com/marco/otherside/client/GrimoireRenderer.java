package com.marco.otherside.client;

import com.marco.otherside.OtherSide;
import com.marco.otherside.magic.Magic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * An equipped grimoire flies open around its owner ({@link Magic#grimoirePos}: circling them about shoulder high,
 * rising and dipping), its pages lifting now and then and a few sparks trailing behind it; it stands upright, open,
 * its pages turned toward the owner, banking into its turn. Only its owner, in first person, sees it almost invisible
 * ({@link #ALPHA}), so it does not get in the way; everyone else (and the owner in third person) sees it solid. It goes
 * through walls and creatures. When a spell
 * leaves it ({@link Magic#clientGrimoireCast}) it flares and turns a page. Drawn for every player (the owner too, in
 * first person) with the enchanting-table book model and the grimoire's own texture.
 */
public final class GrimoireRenderer {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/grimoire_book.png");
    /** How opaque the flying book is to its owner in first person (0..255): almost invisible, like the ghost of a book. */
    static final int ALPHA = 40;
    /** Ticks a cast's flare and page turn take. */
    private static final float CAST_TICKS = 12.0F;

    private static BookModel model;
    /** Per player (entity id): game time of the last cast and the pages turned so far. */
    private static final Int2ObjectMap<long[]> CASTS = new Int2ObjectOpenHashMap<>();

    private GrimoireRenderer() {
    }

    public static void init() {
        Magic.clientGrimoireCast = id -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                long[] cast = CASTS.computeIfAbsent(id, k -> new long[2]);
                cast[0] = mc.level.getGameTime();
                cast[1]++;
            }
        };
    }

    /** Ticks since {@code player} last cast from their grimoire (large: long ago). */
    private static float sinceCast(Player player, float partialTick) {
        long[] cast = CASTS.get(player.getId());
        return cast == null ? 1000.0F : player.level().getGameTime() - cast[0] + partialTick;
    }

    public static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) {
            return;
        }
        if (model == null) {
            model = new BookModel(mc.getEntityModels().bakeLayer(ModelLayers.BOOK));
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drawn = false;
        for (Player player : mc.level.players()) {
            if (player.isInvisible() || player.isSpectator() || !Magic.hasGrimoire(player)) {
                continue;
            }
            double clock = mc.level.getGameTime() + (double) partialTick;
            Vec3 center = player.getPosition(partialTick);
            Vec3 at = Magic.grimoirePos(player, center, clock);
            Vec3 ahead = Magic.grimoirePos(player, center, clock + 2.0D);
            float time = player.tickCount + partialTick;
            if (!mc.isPaused() && mc.level.random.nextFloat() < 0.08F) {
                // sparks left behind as it flies
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.ENCHANT, at.x, at.y + 0.1D, at.z, (at.x - ahead.x) * 2.0D, 0.05D,
                        (at.z - ahead.z) * 2.0D);
            }
            float since = sinceCast(player, partialTick);
            long[] cast = CASTS.get(player.getId());
            // a cast turns half a page more, eased in
            float turned = cast == null ? 0.0F : cast[1] * 0.5F - 0.5F * (1.0F - ease(Math.min(1.0F, since / CAST_TICKS)));
            float flip = time * 0.006F + turned;

            pose.pushPose();
            pose.translate(at.x - camera.x, at.y - camera.y + Mth.sin(time * 0.08F) * 0.06F, at.z - camera.z);
            // standing upright, spine up, its open pages turned toward the owner, leaning back a touch and banking into the turn
            double toX = center.x - at.x;
            double toZ = center.z - at.z;
            pose.mulPose(Axis.YP.rotation((float) -Math.atan2(toZ, toX)));
            pose.mulPose(Axis.XP.rotationDegrees(-14.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(10.0F + Mth.sin(time * 0.05F) * 3.0F));
            pose.scale(1.0F, 1.0F, 1.0F);
            float right = Mth.clamp(Mth.frac(flip + 0.25F) * 1.6F - 0.3F, 0.0F, 1.0F);
            float left = Mth.clamp(Mth.frac(flip + 0.75F) * 1.6F - 0.3F, 0.0F, 1.0F);
            model.setupAnim(time, right, left, 1.0F);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at));
            // a faint glow of its own
            light = LightTexture.pack(Math.max(LightTexture.block(light), 9), LightTexture.sky(light));
            boolean ghost = player == mc.player && mc.options.getCameraType().isFirstPerson();
            if (ghost && com.marco.otherside.client.magic.SpellMenuRenderer.ownOpen()) {
                pose.popPose(); // flying round the eyes, it would pass in front of the spell menu's cards
                continue;
            }
            model.render(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY,
                    (ghost ? ALPHA : 255) << 24 | 0xFFFFFF);
            if (since < CAST_TICKS) {
                int c = (int) (255.0F * (1.0F - since / CAST_TICKS));
                model.render(pose, buffers.getBuffer(RenderType.eyes(TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        0xFF000000 | c << 16 | c << 8 | c);
            }
            pose.popPose();
            drawn = true;
        }
        if (drawn) {
            buffers.endBatch(RenderType.entityTranslucent(TEXTURE));
            buffers.endBatch(RenderType.eyes(TEXTURE));
        }
    }

    private static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
