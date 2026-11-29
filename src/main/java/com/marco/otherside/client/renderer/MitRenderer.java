package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.BlockbenchMesh;
import com.marco.otherside.entity.MitEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Mit (1.68.0), drawn from her Blockbench meshes ({@link BlockbenchMesh}, {@code assets/otherside/mesh/mit.json}). She was
 * modelled with her arms held out; here they hang by her sides, and the rest is posed by code:
 * <ul>
 * <li>she floats a little above the ground, bobbing slowly, her legs hanging loose and lagging the bob;</li>
 * <li>idle: she breathes (chest rising, shoulders following a little late), sways her weight, her head follows whoever is
 * near, and her arms swing gently out of step with each other;</li>
 * <li>talking: she lifts her right hand and waves (a little dip first, an ease into the raise, the forearm swinging behind the
 * upper arm), then lowers it again.</li>
 * </ul>
 */
public class MitRenderer extends EntityRenderer<MitEntity> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/mit.png");
    public static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mit");
    /** Her height in blocks (to the top of her hair). */
    public static final float HEIGHT = 1.75F;
    /** How far down her arms hang from the pose she was made in (radians). */
    private static final float ARMS_DOWN = 1.30F;

    public MitRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(MitEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(MitEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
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
            mesh.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), pose, light, overlay, -1);
            stack.popPose();
        }
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    /** How high she floats at {@code age} ticks (blocks): 0.35 up, bobbing 0.08 either way every ~4 seconds. */
    public static float hover(float age) {
        return 0.35F + Mth.sin(age * 0.08F) * 0.08F;
    }

    /** Smooth step 0..1. */
    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /**
     * Her pose at {@code age} ticks: {@code headYaw}/{@code pitch} where her head looks (degrees, from her body), {@code talk}
     * the ticks of talking left (0: not talking). Public for the demo.
     */
    public static BlockbenchMesh.Pose pose(BlockbenchMesh mesh, float age, float headYaw, float pitch, float talk) {
        BlockbenchMesh.Pose p = mesh.pose();
        int body = mesh.bone("tronco");
        int neck = mesh.bone("pescoco");
        int head = mesh.bone("cabeca");
        int armL = mesh.bone("braco1");
        int armR = mesh.bone("braco2");
        int foreL = mesh.bone("antebraco1");
        int foreR = mesh.bone("antebraco2");
        int handL = mesh.bone("mao");
        int handR = mesh.bone("mao2");
        int cape = mesh.bone("capa");

        // breathing: the chest rises, the shoulders follow a beat later
        float breath = Mth.sin(age * 0.075F);
        float late = Mth.sin(age * 0.075F - 0.6F);
        p.move(body, 0.0F, breath * 0.12F, 0.0F);
        // the weight swaying from foot to foot, slowly
        float sway = Mth.sin(age * 0.031F);
        p.rotate(body, 0.0F, sway * 0.03F, sway * 0.012F);
        // the cape stirring, lifted a little by the float and trailing its bob
        p.rotate(cape, Mth.sin(age * 0.08F - 1.2F) * 0.05F + 0.06F, 0.0F, 0.0F);

        // floating: the legs hang loose, toes down, swinging a beat behind the body's bob (overlap), not in step
        int legL = mesh.bone("perna1");
        int legR = mesh.bone("perna2");
        int shinL = mesh.bone("baixo1");
        int shinR = mesh.bone("baixo2");
        int footL = mesh.bone("pe1");
        int footR = mesh.bone("pe2");
        float bobLate = Mth.sin(age * 0.08F - 0.9F);
        float bobLater = Mth.sin(age * 0.08F - 1.6F);
        p.rotate(legL, -0.10F - bobLate * 0.05F, 0.0F, 0.03F);
        p.rotate(legR, 0.06F - bobLate * 0.04F, 0.0F, -0.03F);
        p.rotate(shinL, 0.22F + bobLater * 0.06F, 0.0F, 0.0F);
        p.rotate(shinR, 0.12F + bobLater * 0.05F, 0.0F, 0.0F);
        p.rotate(footL, 0.35F + bobLater * 0.05F, 0.0F, 0.0F);
        p.rotate(footR, 0.30F + bobLater * 0.04F, 0.0F, 0.0F);

        // the head: where she looks (it leads; the neck takes a little of it), and a small tilt now and then
        float yaw = Mth.clamp(headYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD;
        float look = Mth.clamp(pitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        float tilt = Mth.sin(age * 0.023F) * 0.05F;
        p.rotate(neck, -look * 0.25F, -yaw * 0.25F, 0.0F);
        p.rotate(head, -look * 0.75F, -yaw * 0.75F, tilt);

        // the arms hang by her sides, a little away from the body, swinging out of step (no twins)
        float swingL = Mth.sin(age * 0.06F) * 0.03F;
        float swingR = Mth.sin(age * 0.06F + 1.9F) * 0.025F;
        p.rotate(armL, 0.0F, 0.08F + swingL, ARMS_DOWN - late * 0.02F);
        p.rotate(armR, 0.0F, -0.08F - swingR, -ARMS_DOWN + late * 0.02F);
        // elbows bent a touch forward, hands relaxed
        p.rotate(foreL, 0.0F, 0.22F, 0.0F);
        p.rotate(foreR, 0.0F, -0.18F, 0.0F);
        p.rotate(handL, 0.0F, 0.1F, 0.06F);
        p.rotate(handR, 0.0F, -0.1F, -0.06F);

        if (talk > 0.0F) {
            // the wave: from the start, raise (with a little dip first), wave, and lower at the end
            float t = MitEntity.TALK_TICKS - talk; // ticks since she began
            float up = ease((t - 3.0F) / 9.0F) - ease((t - (MitEntity.TALK_TICKS - 14.0F)) / 12.0F);
            float dip = t < 4.0F ? Mth.sin(t / 4.0F * Mth.PI) * 0.08F : 0.0F; // anticipation
            // the upper arm goes from hanging to raised out to the side, forward a little
            p.rotate(armR, 0.0F, -0.35F * up, (ARMS_DOWN + 0.55F) * up + dip);
            // the forearm swings side to side, a beat behind the arm; the hand lags it again
            float wave = Mth.sin(t * 0.55F) * up;
            float waveLate = Mth.sin(t * 0.55F - 0.7F) * up;
            p.rotate(foreR, 0.0F, 0.18F * up, (-0.9F + wave * 0.45F) * up);
            p.rotate(handR, 0.0F, 0.0F, waveLate * 0.3F);
            // her head tips toward the one she talks to, and her body leans in a little
            p.rotate(head, 0.0F, 0.0F, -0.08F * up);
            p.rotate(body, 0.04F * up, 0.0F, 0.0F);
        }
        return p;
    }
}
