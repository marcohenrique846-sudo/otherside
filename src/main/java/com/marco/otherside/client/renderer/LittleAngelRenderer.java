package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.AngelPose;
import com.marco.otherside.client.model.BlockbenchMesh;
import com.marco.otherside.client.model.MeshAnimation;
import com.marco.otherside.entity.LittleAngelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Little Angel (1.74.0: the armoured angel made in Blockbench, drawn from its meshes, {@link BlockbenchMesh}, and posed
 * by {@link AngelPose}): the armour, then what shines on it (the stones, the halo, the runes of the blade; whiter in the
 * sky), the arc of light its greatsword leaves as it cuts, the stolen Ancient Sword in its left hand, its sword spinning
 * through the air when thrown, and the column of golden light it comes down in. In its wrath (1.75.0) what shines on it
 * burns red-gold, and so do the arcs of its blade. (Its spells are drawn by {@code client/AngelSpells}.)
 */
public class LittleAngelRenderer extends EntityRenderer<LittleAngelEntity> {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/angel.png");
    public static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/angel_glow.png");
    /** A pixel of its model, in blocks: sixteenths, a little larger: about 6.5 blocks from its rags to its wings' peaks. */
    public static final float PIXEL = 1.15F / 16.0F;
    /** How far (pixels) it is lifted so that the lowest of its rags hangs just above the ground. */
    private static final float LIFT = 4.0F;
    /** In a screen (the bestiary) it is drawn smaller, to fit its wings in. */
    private static final float IN_SCREEN = 0.62F;
    /** The blade of its greatsword, below the point its sword hangs from (pixels). */
    private static final float BLADE_ROOT = -10.0F;
    private static final float BLADE_TIP = -41.0F;
    /** Its own faint golden light: never less block light than this on it. */
    private static final int OWN_LIGHT = 6;
    /** Its faces are lit mostly as if they looked at the sky, so that against the light it is not a black shape. */
    private static final float SOFT_SHADE = 0.72F;

    private final ItemRenderer itemRenderer;

    public LittleAngelRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 2.0F;
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(LittleAngelEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(LittleAngelEntity entity, Frustum frustum, double x, double y, double z) {
        // its wings reach far past its body (and the light it comes down in, or bursts into, far above)
        return entity.shouldRender(x, y, z) && frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    /** What it is doing now, for posing it. */
    private static AngelPose.Doing doing(LittleAngelEntity entity, float partial) {
        float age = entity.tickCount + partial;
        float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - bodyYaw);
        float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        return new AngelPose.Doing(age, entity.getAttackState(), Math.max(0.0F, entity.getStateAge(age)), entity.getPreviousState(),
                entity.getPreviousStateAge(), entity.getFlap(partial), headYaw, pitch,
                entity.deathTime > 0 ? entity.deathTime + partial : -1.0F, entity.hasStolenSword());
    }

    @Override
    public void render(LittleAngelEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        BlockbenchMesh mesh = BlockbenchMesh.get(AngelPose.MESH);
        boolean screen = GlowRenderTypes.inScreen();
        // (1.76.0: burst into light, nothing of it is left)
        boolean gone = !screen && entity.deathTime >= LittleAngelEntity.DEATH_BURST + 1;
        if (mesh != null && !entity.isInvisible() && !gone) {
            MeshAnimation anims = MeshAnimation.get(AngelPose.MESH);
            AngelPose.Doing doing = screen ? AngelPose.Doing.idle(entity.tickCount + partial) : doing(entity, partial);
            Matrix4f[] mats = mesh.matrices(AngelPose.pose(mesh, anims, doing));
            float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
            boolean shadow = com.marco.otherside.client.CinematicShader.irisShadowPass();
            int sword = mesh.bone("espada");
            boolean[] hidden = null;
            if (!screen && entity.isSwordThrown() && !entity.hasStolenSword() && sword >= 0) {
                hidden = new boolean[mesh.bones.size()];
                hidden[sword] = true;
            }
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            float size = PIXEL * (screen ? IN_SCREEN : 1.0F);
            stack.scale(size, size, size);
            stack.translate(0.0F, LIFT, 0.0F);
            // red when struck; as the light takes it, whiter and whiter instead
            int overlay = entity.deathTime > 0
                    ? OverlayTexture.pack(OverlayTexture.u(whiten(entity.deathTime + partial)), OverlayTexture.v(false))
                    : LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            mesh.draw(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), mats, hidden, false,
                    screen ? LightTexture.FULL_BRIGHT : LightTexture.pack(Math.max(LightTexture.block(light), OWN_LIGHT), LightTexture.sky(light)),
                    overlay, -1, SOFT_SHADE);
            if (!shadow) {
                mesh.draw(stack, buffers.getBuffer(RenderType.eyes(GLOW)), mats, hidden, true, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, glow(entity, partial), 0.0F);
            }
            if (!screen && entity.hasStolenSword() && !entity.isSwordThrown()) {
                renderStolen(entity, mesh, mats, stack, buffers, light);
            }
            stack.popPose();
            if (!screen && !shadow) {
                renderCut(mesh, anims, doing, bodyYaw, entity.isWrathful() ? 0.45F : 0.82F, stack, buffers);
                if (entity.getAttackState() == LittleAngelEntity.STATE_DESCENDING) {
                    renderPillar(doing.stateAge(), entity.tickCount + partial, stack, buffers);
                }
            }
        }
        if (!screen && entity.isSwordThrown()) {
            renderThrownSword(entity, mesh, partial, stack, buffers);
        }
        if (!screen && entity.deathTime > 0 && !com.marco.otherside.client.CinematicShader.irisShadowPass()) {
            renderFall(entity.deathTime + partial, stack, buffers);
        }
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    /** How bright what shines on it burns: breathing slowly, brighter in the sky, flaring as it arrives and as it falls. */
    private static int glow(LittleAngelEntity entity, float partial) {
        float age = entity.tickCount + partial;
        float level = (entity.isSkyPhase() ? 0.95F : 0.82F) + 0.12F * Mth.sin(age * 0.15F);
        if (entity.getAttackState() == LittleAngelEntity.STATE_DESCENDING) {
            float since = entity.getStateAge(age) - LittleAngelEntity.ARRIVE_OPEN;
            level += since < 0.0F ? 0.0F : Math.max(0.0F, 1.0F - since / 30.0F);
        }
        if (entity.deathTime > 0) {
            // flickering as it fails, then burning whole as it is raised
            float flicker = entity.deathTime < LittleAngelEntity.DEATH_RISE ? 0.5F + 0.5F * Mth.sin(age * 1.7F) * Mth.sin(age * 0.43F) : 1.0F;
            level = Mth.clamp(flicker, 0.15F, 1.0F);
        }
        if (entity.getAttackState() == LittleAngelEntity.STATE_WRATH) {
            level = 0.9F + 0.1F * Mth.sin(age * 1.3F);
        }
        int v = (int) (255.0F * Mth.clamp(level, 0.0F, 1.0F));
        if (entity.isWrathful() && entity.deathTime == 0) {
            // an angry flicker toward red
            float flicker = 0.5F + 0.5F * Mth.sin(age * 0.7F);
            return FastColor.ARGB32.color(255, v, (int) (v * (0.45F + 0.2F * flicker)), (int) (v * (0.22F + 0.12F * flicker)));
        }
        return FastColor.ARGB32.color(255, v, v, v);
    }

    /** How white the light has taken it, {@code t} ticks into its fall (the overlay's 0..1): flashing, then whole. */
    private static float whiten(float t) {
        float flash = Math.max(flashAt(t, 5.0F), flashAt(t, 22.0F)) * 0.75F;
        float rising = Mth.clamp((t - LittleAngelEntity.DEATH_RISE) / (LittleAngelEntity.DEATH_BURST - LittleAngelEntity.DEATH_RISE), 0.0F, 1.0F);
        return Math.min(0.95F, Math.max(flash, rising * rising * 0.95F));
    }

    private static float flashAt(float t, float at) {
        return t < at || t > at + 12.0F ? 0.0F : 1.0F - (t - at) / 12.0F;
    }

    /**
     * The light of its fall: shafts breaking out of its chest, more each time, longer and turning as it is raised; a ring
     * along the ground where its knees strike; and, when it bursts, a column to the sky that thins away with rings racing out.
     */
    private static void renderFall(float t, PoseStack stack, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f pose = stack.last().pose();
        float heart = 2.9F;
        if (t < LittleAngelEntity.DEATH_BURST) {
            int rays = t < 5.0F ? 0 : t < 22.0F ? 6 : t < LittleAngelEntity.DEATH_RISE ? 11 : 11 + (int) ((t - LittleAngelEntity.DEATH_RISE) * 0.6F);
            float rising = Mth.clamp((t - LittleAngelEntity.DEATH_RISE) / 38.0F, 0.0F, 1.0F);
            for (int i = 0; i < rays; i++) {
                float seed = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F);
                float seed2 = Mth.frac(Mth.sin(i * 78.233F) * 24634.635F);
                float around = seed * Mth.TWO_PI + t * 0.012F * (i % 2 == 0 ? 1.0F : -1.0F) * (1.0F + rising * 3.0F);
                float up = (seed2 - 0.4F) * 2.2F;
                Vector3f dir = new Vector3f(Mth.cos(around) * Mth.cos(up), Mth.sin(up), Mth.sin(around) * Mth.cos(up));
                float born = i < 6 ? 5.0F : i < 11 ? 22.0F : LittleAngelEntity.DEATH_RISE + (i - 11) / 0.6F;
                float grow = Mth.clamp((t - born) / 6.0F, 0.0F, 1.0F);
                float flicker = 0.65F + 0.35F * Mth.sin(t * (0.5F + seed) + i * 2.0F);
                float length = (2.5F + 4.0F * seed2 + 9.0F * rising) * grow * flicker;
                Vector3f from = new Vector3f(0.0F, heart, 0.0F);
                Vector3f to = new Vector3f(dir).mul(length).add(from);
                Vector3f side = new Vector3f(dir).cross(0.0F, 1.0F, 0.01F).normalize().mul((0.14F + 0.3F * seed) * (1.0F + rising));
                float alpha = (0.4F + 0.35F * rising) * grow * flicker;
                ribbon(out, pose, from, from, new Vector3f(to).add(side), new Vector3f(to).sub(side), 1.0F, 0.9F, 0.55F, alpha, alpha, 0.0F, 0.0F);
            }
        }
        float knees = t - LittleAngelEntity.DEATH_IMPACT;
        if (knees >= 0.0F && knees < 18.0F) {
            // (its feet are at the ground then)
            shock(out, pose, 0.12F, 1.0F + knees * 0.7F, 1.2F, 0.7F * (1.0F - knees / 18.0F));
        }
        float since = t - LittleAngelEntity.DEATH_BURST;
        if (since >= 0.0F) {
            float left = 1.0F - Mth.clamp(since / (LittleAngelEntity.DEATH_DURATION - LittleAngelEntity.DEATH_BURST), 0.0F, 1.0F);
            float wide = Mth.clamp(since / 5.0F, 0.0F, 1.0F);
            for (int shell = 0; shell < 3; shell++) {
                float radius = (0.6F + shell * 1.2F) * wide * (0.35F + 0.65F * left);
                float alpha = left * (shell == 0 ? 0.75F : shell == 1 ? 0.3F : 0.13F);
                for (int i = 0; i < 18; i++) {
                    float a0 = Mth.TWO_PI * i / 18 + t * 0.03F * (shell + 1);
                    float a1 = a0 + Mth.TWO_PI / 18;
                    Vector3f b0 = new Vector3f(Mth.cos(a0) * radius, -6.0F, Mth.sin(a0) * radius);
                    Vector3f b1 = new Vector3f(Mth.cos(a1) * radius, -6.0F, Mth.sin(a1) * radius);
                    ribbon(out, pose, b0, b1, new Vector3f(b1.x, 60.0F, b1.z), new Vector3f(b0.x, 60.0F, b0.z), 1.0F, 0.9F,
                            shell == 0 ? 0.75F : 0.45F, alpha, alpha, 0.0F, 0.0F);
                }
            }
            // rings racing out, one after another (from the ground it left, four blocks under it)
            for (int n = 0; n < 3; n++) {
                float k = (since - n * 6.0F) / 22.0F;
                if (k > 0.0F && k < 1.0F) {
                    shock(out, pose, -3.85F, 1.0F + k * 17.0F, 1.8F, 0.65F * (1.0F - k));
                    shock(out, pose, heart, 0.5F + k * 11.0F, 0.8F, 0.35F * (1.0F - k));
                }
            }
        }
    }

    /** A flat ring of light at height {@code y}, from {@code radius} in to {@code radius - width}. */
    private static void shock(VertexConsumer out, Matrix4f pose, float y, float radius, float width, float alpha) {
        float inner = Math.max(0.0F, radius - width);
        for (int i = 0; i < 40; i++) {
            float a0 = Mth.TWO_PI * i / 40;
            float a1 = a0 + Mth.TWO_PI / 40;
            ribbon(out, pose, new Vector3f(Mth.cos(a0) * radius, y, Mth.sin(a0) * radius),
                    new Vector3f(Mth.cos(a1) * radius, y, Mth.sin(a1) * radius),
                    new Vector3f(Mth.cos(a1) * inner, y, Mth.sin(a1) * inner),
                    new Vector3f(Mth.cos(a0) * inner, y, Mth.sin(a0) * inner), 1.0F, 0.86F, 0.45F, alpha, alpha, 0.0F, 0.0F);
        }
    }

    /** The Ancient Sword it took, long, in its left fist: the blade out past the thumb. */
    private void renderStolen(LittleAngelEntity entity, BlockbenchMesh mesh, Matrix4f[] mats, PoseStack stack, MultiBufferSource buffers,
                              int light) {
        int hand = mesh.bone("mao_esquerda");
        if (hand < 0) {
            return;
        }
        BlockbenchMesh.Bone bone = mesh.bones.get(hand);
        Vector3f grip = mats[hand].transformPosition(new Vector3f(bone.px() + 1.5F, bone.py() - 2.3F, bone.pz()));
        // the flat sprite: its diagonal (the blade) along the hand's -z (out past the thumb), its face to the palm's side
        float r = Mth.sqrt(0.5F);
        Matrix3f sprite = new Matrix3f(r, r, 0.0F, -r, r, 0.0F, 0.0F, 0.0F, 1.0F);
        Matrix3f held = new Matrix3f(0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F);
        Quaternionf turn = new Quaternionf().setFromNormalized(held.mul(sprite.transpose()));
        stack.pushPose();
        stack.translate(grip.x, grip.y, grip.z);
        stack.mulPose(mats[hand].getNormalizedRotation(new Quaternionf()));
        stack.mulPose(turn);
        stack.scale(34.0F, 34.0F, 34.0F);
        stack.translate(0.29F, 0.29F, 0.0F);
        this.itemRenderer.renderStatic(entity.getStolenSwordForRender(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                stack, buffers, entity.level(), entity.getId());
        stack.popPose();
    }

    /** The sword flying, spinning flat: the stolen Ancient Sword if it has one, else its own greatsword. */
    private void renderThrownSword(LittleAngelEntity entity, BlockbenchMesh mesh, float partial, PoseStack stack, MultiBufferSource buffers) {
        Vec3 at = entity.getThrownPos();
        Vec3 origin = entity.getPosition(partial);
        float spin = (entity.tickCount + partial) * 40.0F;
        stack.pushPose();
        stack.translate(at.x - origin.x, at.y - origin.y, at.z - origin.z);
        stack.mulPose(Axis.YP.rotationDegrees(spin));
        stack.mulPose(Axis.XP.rotationDegrees(90.0F));
        ItemStack stolen = entity.getStolenSwordForRender();
        if (!stolen.isEmpty()) {
            stack.scale(2.4F, 2.4F, 2.4F);
            this.itemRenderer.renderStatic(stolen, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, stack, buffers,
                    entity.level(), entity.getId());
        } else if (mesh != null) {
            int sword = mesh.bone("espada");
            stack.scale(PIXEL, PIXEL, PIXEL);
            stack.translate(0.0F, 19.0F, 0.0F); // spinning about the middle of it
            mesh.drawLoose(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), sword, false, 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
            mesh.drawLoose(stack, buffers.getBuffer(RenderType.eyes(GLOW)), sword, true, 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
        }
        stack.popPose();
    }

    /** Whether the blade is sweeping now: the ticks round each stroke. */
    private static boolean sweeping(int state, float age) {
        return switch (state) {
            case LittleAngelEntity.STATE_SLASH -> age > LittleAngelEntity.SLASH_HIT - 2 && age < LittleAngelEntity.SLASH_HIT + 5
                    || age > LittleAngelEntity.SLASH_HIT_2 - 2 && age < LittleAngelEntity.SLASH_HIT_2 + 5;
            case LittleAngelEntity.STATE_TELEPORT -> age > LittleAngelEntity.TELEPORT_HIT - 3 && age < LittleAngelEntity.TELEPORT_HIT + 5;
            case LittleAngelEntity.STATE_HALO_BURST -> age > 14.0F && age < LittleAngelEntity.BURST_IMPACT + 5;
            case LittleAngelEntity.STATE_CROSS -> age > LittleAngelEntity.CROSS_PLANT - 6 && age < LittleAngelEntity.CROSS_PLANT + 4;
            case LittleAngelEntity.STATE_PHANTOM -> {
                float into = age - LittleAngelEntity.PHANTOM_FIRST;
                float within = into % LittleAngelEntity.PHANTOM_BETWEEN;
                yield into >= 0.0F && into < 3 * LittleAngelEntity.PHANTOM_BETWEEN && within > LittleAngelEntity.PHANTOM_CUT - 3
                        && within < LittleAngelEntity.PHANTOM_CUT + 4;
            }
            default -> false;
        };
    }

    /**
     * The arc of light behind the greatsword: where the blade was over the last few ticks (posed again for each moment, so the
     * arc is round whatever the frame rate), fading toward its tail.
     */
    private static void renderCut(BlockbenchMesh mesh, MeshAnimation anims, AngelPose.Doing d, float bodyYaw, float green,
                                  PoseStack stack, MultiBufferSource buffers) {
        int sword = mesh.bone("espada");
        if (sword < 0 || d.death() >= 0.0F || !sweeping(d.state(), d.stateAge())) {
            return;
        }
        BlockbenchMesh.Bone bone = mesh.bones.get(sword);
        int steps = 10;
        Vector3f[] root = new Vector3f[steps];
        Vector3f[] tip = new Vector3f[steps];
        for (int i = 0; i < steps; i++) {
            float back = i * 0.38F;
            AngelPose.Doing then = new AngelPose.Doing(d.age() - back, d.state(), Math.max(0.0F, d.stateAge() - back), d.previous(),
                    d.previousAge(), d.flap(), d.headYaw(), d.headPitch(), d.death(), d.stolen());
            Matrix4f m = mesh.matrices(AngelPose.pose(mesh, anims, then))[sword];
            root[i] = place(m.transformPosition(new Vector3f(bone.px(), bone.py() + BLADE_ROOT, bone.pz())), bodyYaw);
            tip[i] = place(m.transformPosition(new Vector3f(bone.px(), bone.py() + BLADE_TIP, bone.pz())), bodyYaw);
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f pose = stack.last().pose();
        for (int i = 0; i < steps - 1; i++) {
            float a = 0.75F * (1.0F - i / (float) (steps - 1));
            float b = 0.75F * (1.0F - (i + 1) / (float) (steps - 1));
            ribbon(out, pose, root[i], tip[i], tip[i + 1], root[i + 1], 1.0F, green, green * 0.46F, a * 0.35F, a, b, b * 0.35F);
        }
    }

    /** A point of the model (pixels) where it is drawn, from the entity's feet (blocks). */
    private static Vector3f place(Vector3f p, float bodyYaw) {
        return p.add(0.0F, LIFT, 0.0F).mul(PIXEL).rotateY((180.0F - bodyYaw) * Mth.DEG_TO_RAD);
    }

    private static void ribbon(VertexConsumer out, Matrix4f pose, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float red,
                               float green, float blue, float aa, float ab, float ac, float ad) {
        Vector3f[] p = {a, b, c, d};
        float[] alpha = {aa, ab, ac, ad};
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, p[i].x, p[i].y, p[i].z).setColor(red, green, blue, alpha[i]);
        }
        for (int i = 3; i >= 0; i--) { // the other side too
            out.addVertex(pose, p[i].x, p[i].y, p[i].z).setColor(red, green, blue, alpha[i]);
        }
    }

    /** The column of golden light round it as it comes down, narrowing away once its wings are open. */
    private static void renderPillar(float stateAge, float age, PoseStack stack, MultiBufferSource buffers) {
        float after = Mth.clamp((stateAge - LittleAngelEntity.ARRIVE_OPEN) / 20.0F, 0.0F, 1.0F);
        float strength = Mth.clamp(stateAge / 12.0F, 0.0F, 1.0F) * (1.0F - after);
        if (strength <= 0.0F) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f pose = stack.last().pose();
        for (int shell = 0; shell < 3; shell++) {
            float radius = (1.5F + shell * 1.3F) * (1.0F + 0.08F * Mth.sin(age * 0.35F + shell)) * (1.0F - after * 0.5F);
            float alpha = strength * (shell == 0 ? 0.34F : shell == 1 ? 0.16F : 0.08F);
            int sides = 16;
            for (int i = 0; i < sides; i++) {
                float a0 = Mth.TWO_PI * i / sides + age * 0.02F * (shell + 1);
                float a1 = a0 + Mth.TWO_PI / sides;
                Vector3f b0 = new Vector3f(Mth.cos(a0) * radius, 0.0F, Mth.sin(a0) * radius);
                Vector3f b1 = new Vector3f(Mth.cos(a1) * radius, 0.0F, Mth.sin(a1) * radius);
                ribbon(out, pose, b0, b1, new Vector3f(b1.x, 48.0F, b1.z), new Vector3f(b0.x, 48.0F, b0.z), 1.0F, 0.86F, 0.42F,
                        alpha, alpha, 0.0F, 0.0F);
            }
        }
    }
}
