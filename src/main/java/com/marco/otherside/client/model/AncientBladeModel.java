package com.marco.otherside.client.model;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.renderer.GlowRenderTypes;
import com.marco.otherside.entity.AncientBladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Ancient Blade, tip down. 1.104.0: the sword of the user's sheet, a mesh made by {@code tools/ancient_blade_1104_model.py}
 * ({@code mesh/ancient_blade.json}: the metal and, drawn apart because light goes through it, the crystal). The one part here only
 * holds the pose: its pivot is the middle of the sword, so it tilts, points and spins round its centre.
 * Model units: the renderer scales it by 1.5 (51 px tall = 4.8 blocks).
 */
public class AncientBladeModel extends HierarchicalModel<AncientBladeEntity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancient_blade"), "main");
    private static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "ancient_blade");

    private static final float HALF_PI = Mth.HALF_PI;
    /** How deep (model px) the blade is buried while planted in the stone. */
    static final float SINK = 13.4F;
    /** Drop (model px) that brings the flat-spinning blade to waist height. */
    private static final float SPIN_DROP = (float) ((2.25D - AncientBladeEntity.SPIN_HEIGHT) / 1.5D * 16.0D);

    // a pose: where the middle is, how it is turned, and its turn about its own length
    public static final int X = 0, Y = 1, Z = 2, XROT = 3, YROT = 4, ZROT = 5, ROLL = 6;

    /** What is remembered of one blade between frames: the pose it left, so that no state begins with a jump, and how brightly it burns. */
    public static final class Memory {
        private int state = -1;
        private float[] from;
        private float[] last;
        private float began;
        private float seen = -1000.0F;
        /** 0 asleep .. 1 striking, eased. */
        public float power;
    }

    private static final Map<AncientBladeEntity, Memory> MEMORIES = new WeakHashMap<>();

    private final ModelPart root;
    private final ModelPart blade;
    private float roll;

    public AncientBladeModel(ModelPart root) {
        super(AncientBladeModel::metal);
        this.root = root;
        this.blade = root.getChild("blade");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("blade", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    // ------------------------------------------------------------------------------------------------- drawing the mesh

    /** (In a screen the world's handedness is turned, so there both sides are drawn.) */
    public static RenderType metal(ResourceLocation texture) {
        return GlowRenderTypes.inScreen() ? RenderType.entityCutoutNoCull(texture) : RenderType.entityCutout(texture);
    }

    /** From a model part's space (sixteenths, y down) into the mesh's (pixels, y up); the front stays the front. */
    public static void toMesh(PoseStack pose, float roll) {
        pose.mulPose(Axis.YP.rotation(roll));
        pose.mulPose(Axis.ZP.rotation(Mth.PI));
        pose.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
    }

    /** The metal ({@code crystal} false) or the crystal, at the pose stack's origin. */
    public static void drawMesh(PoseStack pose, VertexConsumer out, boolean crystal, float roll, int light, int overlay, int color) {
        BlockbenchMesh mesh = BlockbenchMesh.get(MESH);
        if (mesh == null) {
            return;
        }
        pose.pushPose();
        toMesh(pose, roll);
        boolean[] hidden = new boolean[mesh.bones.size()];
        int glass = mesh.bone("crystal");
        for (int i = 0; i < hidden.length; i++) {
            hidden[i] = i == glass != crystal;
        }
        mesh.draw(pose, out, mesh.matrices(mesh.pose()), hidden, false, light, overlay, color, 0.0F);
        pose.popPose();
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int color) {
        pose.pushPose();
        this.blade.translateAndRotate(pose);
        drawMesh(pose, out, false, this.roll, light, overlay, color);
        pose.popPose();
    }

    public ModelPart blade() {
        return this.blade;
    }

    public float roll() {
        return this.roll;
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    // ------------------------------------------------------------------------------------------------- its moves

    public static Memory memory(AncientBladeEntity entity) {
        return MEMORIES.computeIfAbsent(entity, e -> new Memory());
    }

    @Override
    public void setupAnim(AncientBladeEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        int state = entity.getAttackState();
        float[] to = aim(entity, entity.getStateAge(ageInTicks), ageInTicks, headPitch * Mth.DEG_TO_RAD);
        Memory memory = memory(entity);
        float since = ageInTicks - memory.seen;
        if (memory.state != state) {
            memory.from = since >= 0.0F && since < 10.0F ? memory.last : null;
            memory.began = ageInTicks;
            memory.state = state;
        }
        float wanted = power(entity);
        memory.power = since < 0.0F || since > 40.0F ? wanted : Mth.lerp(1.0F - (float) Math.exp(-since * 0.22F), memory.power, wanted);
        memory.seen = ageInTicks;
        // out of the pose it was in
        float k = memory.from == null ? 1.0F : ease((ageInTicks - memory.began) / blend(state));
        if (k < 1.0F) {
            for (int i = 0; i < to.length; i++) {
                float way = to[i] - memory.from[i];
                if (i >= XROT) {
                    way = wrap(way);
                }
                to[i] -= way * (1.0F - k);
            }
        }
        memory.last = to;
        this.blade.setPos(to[X], to[Y], to[Z]);
        this.blade.setRotation(to[XROT], to[YROT], to[ZROT]);
        this.roll = to[ROLL];
    }

    /** How many ticks it takes to come out of the last state's pose into this one's. */
    private static float blend(int state) {
        return switch (state) {
            case AncientBladeEntity.STATE_LUNGING, AncientBladeEntity.STATE_STUCK_GROUND, AncientBladeEntity.STATE_STUCK_WALL -> 1.5F;
            case AncientBladeEntity.STATE_IDLE, AncientBladeEntity.STATE_RETURNING -> 9.0F;
            case AncientBladeEntity.STATE_DORMANT -> 2.0F;
            default -> 5.0F;
        };
    }

    private static float power(AncientBladeEntity entity) {
        float rage = entity.isEnraged() ? 0.2F : 0.0F;
        if (entity.deathTime > 0) {
            return 1.0F;
        }
        return switch (entity.getAttackState()) {
            case AncientBladeEntity.STATE_DORMANT -> 0.0F;
            case AncientBladeEntity.STATE_AWAKENING -> 0.7F;
            case AncientBladeEntity.STATE_IDLE, AncientBladeEntity.STATE_RETURNING -> 0.3F + rage;
            case AncientBladeEntity.STATE_STUCK_WALL, AncientBladeEntity.STATE_STUCK_GROUND -> 0.12F + rage;
            default -> 1.0F;
        };
    }

    /**
     * The pose {@code age} ticks into the state it is in (a function of time alone, so that the trail of light can ask where the
     * blade was a moment ago).
     */
    public static float[] aim(AncientBladeEntity entity, float age, float ageInTicks, float pitch) {
        float[] p = new float[7];
        float bob = Mth.sin(ageInTicks * 0.09F) * 1.4F + Mth.sin(ageInTicks * 0.037F) * 0.6F;
        if (entity.deathTime > 0) {
            // shaking itself to pieces, faster and faster, rising on its point
            float shake = Mth.clamp((entity.deathTime + Mth.frac(ageInTicks)) / AncientBladeEntity.DEATH_DURATION, 0.0F, 1.0F);
            p[X] = Mth.sin(ageInTicks * 2.7F) * shake * 1.5F;
            p[Y] = -6.0F * ease(shake);
            p[ZROT] = Mth.sin(ageInTicks * 3.1F) * shake * 0.12F;
            p[ROLL] = ageInTicks * 0.05F + 10.0F * shake * shake * shake;
            return p;
        }
        switch (entity.getAttackState()) {
            case AncientBladeEntity.STATE_DORMANT -> {
                p[Y] = SINK;
                p[ZROT] = 0.1F;
                p[XROT] = 0.06F;
            }
            case AncientBladeEntity.STATE_AWAKENING -> {
                // it strains in the stone, comes out with a leap, and turns once as it looks round
                float pull = Mth.clamp(age / 30.0F, 0.0F, 1.0F);
                float out = Mth.clamp((age - 30.0F) / 20.0F, 0.0F, 1.0F);
                p[Y] = SINK * (1.0F - pull * pull * pull) - 5.0F * Mth.sin(out * Mth.PI) * (1.0F - out * 0.4F);
                float tremble = age < 30.0F ? 0.3F + pull : Math.max(0.0F, 1.0F - (age - 30.0F) / 10.0F);
                p[X] = Mth.sin(ageInTicks * 2.3F) * 0.6F * tremble;
                p[ZROT] = 0.1F * (1.0F - pull) + Mth.sin(ageInTicks * 1.9F) * 0.05F * tremble;
                p[YROT] = Mth.TWO_PI * 2.0F * outCubic(out);
            }
            case AncientBladeEntity.STATE_SLASH -> {
                // drawn back beyond the shoulder, held a breath, through, and past it
                float wind = ease(age / (AncientBladeEntity.SLASH_HIT - 3.0F));
                float swing = outCubic((age - AncientBladeEntity.SLASH_HIT + 3.0F) / 5.0F);
                float back = ease((age - AncientBladeEntity.SLASH_HIT - 4.0F) / 5.0F);
                p[Y] = bob * (1.0F - wind) - 1.5F * wind * (1.0F - swing) + 2.0F * swing * (1.0F - back);
                p[XROT] = -HALF_PI * outCubic(age / 6.0F) * (1.0F - back * 0.7F);
                p[YROT] = -1.55F * wind + 3.1F * swing - 1.2F * back;
                p[ZROT] = 0.28F * wind - 0.5F * swing + 0.22F * back;
            }
            case AncientBladeEntity.STATE_LUNGE_WINDUP -> {
                float aim = outBack(age / 9.0F);
                float draw = ease((age - 5.0F) / (AncientBladeEntity.LUNGE_WINDUP - 7.0F));
                p[XROT] = (-HALF_PI + pitch) * aim;
                p[X] = Mth.sin(ageInTicks * 3.0F) * 0.45F * draw;
                p[Y] = bob * (1.0F - draw);
                p[Z] = 6.0F * draw;
                p[ROLL] = Mth.TWO_PI * draw * draw;
            }
            case AncientBladeEntity.STATE_LUNGING -> {
                p[XROT] = -HALF_PI + pitch;
                p[Z] = 6.0F * (1.0F - outCubic(age / 3.0F));
                p[ROLL] = age * 1.05F;
            }
            case AncientBladeEntity.STATE_STUCK_WALL -> {
                p[XROT] = -HALF_PI + pitch;
                p[Z] = -6.0F;
                p[YROT] = quiver(age) + strain(age) * 0.05F * Mth.sin(ageInTicks * 2.3F);
                p[X] = Mth.sin(ageInTicks * 2.0F) * 0.3F * strain(age);
            }
            case AncientBladeEntity.STATE_STUCK_GROUND -> {
                p[Y] = 8.0F;
                p[ZROT] = 0.12F + quiver(age) + strain(age) * 0.05F * Mth.sin(ageInTicks * 2.1F);
                p[ROLL] = strain(age) * 0.16F * Mth.sin(ageInTicks * 1.3F);
            }
            case AncientBladeEntity.STATE_SPIN -> {
                float tilt = outCubic(age / 7.0F);
                // gathering speed, and losing it at the end
                float end = AncientBladeEntity.SPIN_DURATION - 12.0F;
                float turned = age < 10.0F ? age * age / 20.0F : age < end ? age - 5.0F : end - 5.0F + (age - end) - (age - end) * (age - end) / 26.0F;
                p[Y] = SPIN_DROP * tilt;
                p[XROT] = -HALF_PI * tilt + Mth.sin(age * 0.17F) * 0.07F * tilt;
                p[YROT] = turned * 0.95F;
            }
            case AncientBladeEntity.STATE_PLUNGE -> {
                int rise = AncientBladeEntity.PLUNGE_RISE;
                int drop = rise + AncientBladeEntity.PLUNGE_HOVER;
                float up = outCubic(age / rise);
                p[ROLL] = Mth.TWO_PI * 3.0F * up;
                p[Y] = bob * (1.0F - up) + (age < drop ? -3.5F * ease((age - rise) / (AncientBladeEntity.PLUNGE_HOVER - 1.0F)) : -3.5F * (1.0F - outCubic((age - drop) / 2.0F)));
                p[X] = age > rise ? Mth.sin(ageInTicks * 3.0F) * 0.3F : 0.0F;
            }
            case AncientBladeEntity.STATE_RAIN -> {
                // held up to the sky, turning on itself, and brought down again
                float raise = ease(age / 11.0F);
                float lower = ease((AncientBladeEntity.RAIN_DURATION - age) / 9.0F);
                p[XROT] = Mth.PI * raise * lower;
                p[ROLL] = age * 0.16F + age * age * 0.002F;
                p[Y] = bob - 4.0F * raise * lower;
            }
            case AncientBladeEntity.STATE_WAVES -> {
                float first = outCubic((age - 8.5F) / 5.0F);
                float second = entity.isEnraged() ? outCubic((age - 20.5F) / 5.0F) : 0.0F;
                float ready = ease(age / 7.0F);
                float done = ease((age - 26.0F) / 6.0F);
                p[Y] = bob * (1.0F - ready);
                p[XROT] = -HALF_PI * ready * (1.0F - done);
                p[YROT] = (-1.35F * ready + 2.7F * first - 2.7F * second) * (1.0F - done);
                p[ZROT] = (-0.3F * ready + 0.6F * first - 0.6F * second) * (1.0F - done);
            }
            case AncientBladeEntity.STATE_FURY -> {
                float spin = Math.min(age, 40.0F);
                float calm = ease((age - 44.0F) / 16.0F);
                p[ROLL] = spin * spin * 0.02F + Math.max(0.0F, age - 40.0F) * 1.6F - calm * 3.0F;
                p[Y] = -7.0F * ease(age / 24.0F) * (1.0F - calm);
                p[X] = Mth.sin(ageInTicks * 2.5F) * 0.5F * (1.0F - calm);
                p[ZROT] = Mth.sin(ageInTicks * 1.7F) * 0.06F * (1.0F - calm);
            }
            default -> {
                // hovering tip down: it sways, turns a little to and fro, and its point trails behind as it flies
                Vec3 move = entity.position().subtract(entity.xo, entity.yo, entity.zo);
                float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
                float ahead = (float) (-Mth.sin(yaw) * move.x + Mth.cos(yaw) * move.z);
                float aside = (float) (Mth.cos(yaw) * move.x + Mth.sin(yaw) * move.z);
                p[Y] = bob;
                p[XROT] = 0.12F + Mth.sin(ageInTicks * 0.07F) * 0.06F + Mth.clamp(ahead * 1.6F, -0.5F, 0.5F);
                p[ZROT] = Mth.cos(ageInTicks * 0.06F) * 0.06F + Mth.clamp(aside * 1.6F, -0.4F, 0.4F);
                p[ROLL] = Mth.sin(ageInTicks * 0.043F) * 0.22F;
            }
        }
        return p;
    }

    /** Driven into something, it rings. */
    private static float quiver(float age) {
        return Mth.sin(age * 2.4F) * 0.16F * (float) Math.exp(-Math.max(0.0F, age) * 0.22F);
    }

    /** Stuck, it pulls, rests, and pulls harder as its time comes. */
    private static float strain(float age) {
        float pull = Math.max(0.0F, Mth.sin((age - 14.0F) * Mth.TWO_PI / 22.0F));
        return age < 14.0F ? 0.0F : pull * (0.5F + age / AncientBladeEntity.STUCK_DURATION);
    }

    public static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float outCubic(float x) {
        x = 1.0F - Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - x * x * x;
    }

    private static float outBack(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.3F * x * x * x + 1.3F * x * x;
    }

    private static float wrap(float radians) {
        return radians - Mth.TWO_PI * Math.round(radians / Mth.TWO_PI);
    }
}
