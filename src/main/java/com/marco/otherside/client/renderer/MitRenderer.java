package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.BlockbenchMesh;
import com.marco.otherside.client.model.MeshAnimation;
import com.marco.otherside.entity.MitEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Mit (1.68.0), drawn from her Blockbench meshes ({@link BlockbenchMesh}, {@code assets/otherside/mesh/mit.json}).
 * Since 1.70.0 her animations are made in Blockbench ({@code F:/Mod/assets/Mit.bbmodel}, baked by
 * {@code tools/mit_animations_170.js} into {@code mesh/mit_anim.json}, played by {@link MeshAnimation}):
 * <ul>
 * <li>"flutuar" (8 s, loop): she floats in a flying pose, bobbing, breathing, arms spread out and down, the left knee drawn
 * up, the right leg hanging with pointed toes, cape, legs, forearms and hands each a beat late;</li>
 * <li>"acenar" (3.5 s, added on top while she talks): she lifts her right hand and waves, then lowers it.</li>
 * </ul>
 * Her head follows whoever is near (by code). No shadow under her or in a shader pack's shadows, and no shading on her faces
 * (1.70.0: drawn flat, as she looks in Blockbench). Since 1.71.0 she is drawn glowing ({@link GlowRenderTypes}, the game's emissive shader): she
 * shines softly in the dark, and shader packs (Iris) draw her with their unlit "eyes" program, so none shades or shadows her;
 * she also lights the blocks round her (a light block where she floats, {@code FountainPlaza}) and cyan stars twinkle out of
 * her ({@code MitStarParticle}).
 */
public class MitRenderer extends EntityRenderer<MitEntity> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/mit.png");
    public static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mit");
    /** Her height in blocks (to the top of her hair). */
    public static final float HEIGHT = 1.75F;
    /** 1.72.0: the faint glow added over her under other shader packs (a quarter of her colours). */
    private static final int GLOW_OVER = 0xFF404040;

    public MitRenderer(EntityRendererProvider.Context context) {
        super(context);
        // she floats: no shadow under her
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(MitEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(MitEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        // she floats and casts no shadow: not the round one under her (shadowRadius 0), nor a shader pack's
        if (com.marco.otherside.client.CinematicShader.irisShadowPass()) {
            return;
        }
        BlockbenchMesh mesh = BlockbenchMesh.get(MESH);
        if (mesh != null) {
            float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
            float headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - bodyYaw);
            float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            float age = entity.tickCount + partial;
            float talk = entity.talkTicks() > 0 ? entity.talkTicks() - partial : 0.0F;
            BlockbenchMesh.Pose pose = pose(mesh, age, headYaw, pitch, talk);
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            float scale = HEIGHT / ((mesh.maxY - mesh.minY) - 5.0F); // (the halo stands above her hair)
            stack.scale(scale, scale, scale);
            // she floats: a hand's breadth above the ground, rising and sinking slowly (eased, it never stops dead)
            stack.translate(0.0F, -mesh.minY + hover(age) / scale, 0.0F);
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            // 1.71.0: drawn as glowing (emissive) geometry: she shines a little at night, and a shader pack draws her with its unlit
            // "eyes" program, so no pack shades or shadows her
            // 1.72.0: under a shader pack the "eyes" program blended her additively (white and see-through). Under the Other Side
            // pack she is drawn with the beacon's program, which it keeps solid and unlit; other packs (Eclipse, Complementary...)
            // only add a beam's or eyes' light to the picture, so there she is a solid model at full light, every face turned
            // alike (no darker side), with a faint glow added over her
            // 1.74.0: in a screen (her portrait, the bestiary) always cut out: see GlowRenderTypes.inScreen
            if (GlowRenderTypes.inScreen()) {
                mesh.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), pose, LightTexture.FULL_BRIGHT, overlay, -1, true);
            } else if (!com.marco.otherside.client.CinematicShader.irisShaders() || com.marco.otherside.client.OtherSideShaderPack.inUse()) {
                mesh.render(stack, buffers.getBuffer(GlowRenderTypes.glowing(TEXTURE)), pose, light, overlay, GlowRenderTypes.color(), true);
            } else {
                mesh.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), pose, LightTexture.FULL_BRIGHT, overlay, -1, true);
                mesh.render(stack, buffers.getBuffer(RenderType.eyes(TEXTURE)), pose, LightTexture.FULL_BRIGHT, overlay, GLOW_OVER, true);
            }
            stack.popPose();
        }
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    /** How high she floats (blocks): 0.35 up; the bob is in her animation ("flutuar"). */
    public static float hover(float age) {
        return 0.35F;
    }

    /**
     * Her pose at {@code age} ticks (1.70.0: from her animations made in Blockbench, {@code mesh/mit_anim.json}):
     * "flutuar" always, "acenar" added on top while she talks ({@code talk}: the ticks of talking left, 0: not talking), and
     * her head turned by code to {@code headYaw}/{@code pitch} (degrees, from her body), the neck taking a little of it.
     */
    public static BlockbenchMesh.Pose pose(BlockbenchMesh mesh, float age, float headYaw, float pitch, float talk) {
        BlockbenchMesh.Pose p = mesh.pose();
        MeshAnimation anims = MeshAnimation.get(MESH);
        MeshAnimation.Clip idle = anims.clip("flutuar");
        if (idle != null) {
            idle.apply(mesh, p, age, 1.0F);
        }
        MeshAnimation.Clip wave = anims.clip("acenar");
        if (wave != null && talk > 0.0F) {
            wave.apply(mesh, p, MitEntity.TALK_TICKS - talk, 1.0F);
        }
        // the head leads where she looks; the neck takes a quarter of it
        float yaw = Mth.clamp(headYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD;
        float look = Mth.clamp(pitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        p.rotate(mesh.bone("pescoco"), -look * 0.25F, -yaw * 0.25F, 0.0F);
        p.rotate(mesh.bone("cabeca"), -look * 0.75F, -yaw * 0.75F, 0.0F);
        return p;
    }
}
