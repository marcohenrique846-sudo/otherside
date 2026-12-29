package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.CinematicShader;
import com.marco.otherside.client.model.BlockbenchMesh;
import com.marco.otherside.client.model.GuardianPose;
import com.marco.otherside.client.model.MeshAnimation;
import com.marco.otherside.entity.DuneGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 1.98.0: the Dune Guardian, from her Blockbench model ({@code mesh/dune_guardian.json}, {@code tools/dune_guardian}), posed by
 * {@link GuardianPose}: what shines on her (the turquoise, her eyes; embers once she burns), the trail of her khopesh and of
 * her tail, the ray from the jewel of her crown and the sun she holds up.
 */
public class DuneGuardianRenderer extends EntityRenderer<DuneGuardianEntity> {

    public static final ResourceLocation TEXTURE = rl("dune_guardian");
    public static final ResourceLocation TEXTURE_ENRAGED = rl("dune_guardian_enraged");
    private static final ResourceLocation GLOW = rl("dune_guardian_glow");
    private static final ResourceLocation GLOW_ENRAGED = rl("dune_guardian_glow_enraged");
    public static final float SCALE = DuneGuardianEntity.PIXEL;
    private static final int GOLD = 0xFFD257;
    private static final int EMBER = 0xFF6A20;

    public DuneGuardianRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.45F;
    }

    private static ResourceLocation rl(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(DuneGuardianEntity entity) {
        return entity.isEnraged() ? TEXTURE_ENRAGED : TEXTURE;
    }

    @Override
    public boolean shouldRender(DuneGuardianEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.shouldRender(x, y, z) && frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    private static GuardianPose.Doing doing(DuneGuardianEntity entity, float partial) {
        float age = entity.tickCount + partial;
        float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        float yaw = Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot);
        float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        // her eyes go to whoever is looking at her, if they are near, before her head does
        float gazeYaw = 0.0F;
        float gazePitch = 0.0F;
        var viewer = Minecraft.getInstance().player;
        if (viewer != null && viewer.isAlive() && viewer.distanceToSqr(entity) < 24.0D * 24.0D) {
            Vec3 to = viewer.getEyePosition(partial).subtract(entity.getPosition(partial).add(0.0D, 1.6D, 0.0D));
            float toYaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            float toPitch = (float) (Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
            float off = Mth.wrapDegrees(toYaw - yaw);
            if (Math.abs(off) < 80.0F) {
                gazeYaw = off;
                gazePitch = toPitch + pitch;
            }
        }
        return new GuardianPose.Doing(age, entity.getAttackState(), entity.getStateAge(age), entity.getPreviousState(), entity.getPreviousAge(),
                entity.walkAnimation.position(partial), Math.min(1.0F, entity.walkAnimation.speed(partial)), Mth.wrapDegrees(yaw - bodyYaw), pitch, gazeYaw, gazePitch,
                entity.isAggressive(), entity.isEnraged(), entity.deathTime > 0 ? entity.deathTime + partial : -1.0F);
    }

    @Override
    public void render(DuneGuardianEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        BlockbenchMesh mesh = BlockbenchMesh.get(GuardianPose.MESH);
        if (mesh != null && !entity.isInvisible()) {
            MeshAnimation anims = MeshAnimation.get(GuardianPose.MESH);
            boolean screen = GlowRenderTypes.inScreen();
            GuardianPose.Doing doing = screen ? GuardianPose.Doing.idle(entity.tickCount + partial) : doing(entity, partial);
            Matrix4f[] mats = mesh.matrices(GuardianPose.pose(mesh, anims, doing));
            float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
            boolean shadow = CinematicShader.irisShadowPass();
            stack.pushPose();
            // the sand takes her: she sinks into it as she crumbles
            float gone = Mth.clamp((doing.death() - 58.0F) / 22.0F, 0.0F, 1.0F);
            if (gone > 0.0F) {
                stack.translate(0.0F, -gone * gone * 1.05F, 0.0F);
            }
            stack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            stack.scale(SCALE, SCALE, SCALE);
            // (red when struck; not all the while she falls)
            int overlay = entity.deathTime > 6 ? OverlayTexture.NO_OVERLAY : LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            int lit = screen ? LightTexture.FULL_BRIGHT : LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light));
            mesh.draw(stack, buffers.getBuffer(RenderType.entityCutout(this.getTextureLocation(entity))), mats, null, false, lit, overlay, -1, 0.55F);
            if (!shadow) {
                int g = glow(entity, doing);
                mesh.draw(stack, buffers.getBuffer(RenderType.eyes(entity.isEnraged() ? GLOW_ENRAGED : GLOW)), mats, null, true, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        0xFF000000 | g << 16 | g << 8 | g, 0.0F);
            }
            stack.popPose();
            if (!screen && !shadow) {
                GuardianSand.draw(entity, partial, stack, buffers, light);
            }
            if (!screen && !shadow && entity.deathTime == 0) {
                this.trail(mesh, anims, doing, bodyYaw, stack, buffers);
                int state = entity.getAttackState();
                if (state == DuneGuardianEntity.STATE_RAY) {
                    this.ray(entity, mesh, mats, bodyYaw, doing, partial, stack, buffers);
                } else if (state == DuneGuardianEntity.STATE_SUN) {
                    this.sun(doing, stack, buffers);
                } else if (state == DuneGuardianEntity.STATE_AWAKEN || state == DuneGuardianEntity.STATE_ENRAGE || state == DuneGuardianEntity.STATE_DESCEND) {
                    this.burst(doing, stack, buffers);
                } else if (state == DuneGuardianEntity.STATE_DIVE) {
                    this.falling(entity, partial, stack, buffers);
                }
            }
        }
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    /** How bright what shines on her is (0..255): breathing; dark until she wakes, and going out as she falls. */
    private static int glow(DuneGuardianEntity entity, GuardianPose.Doing d) {
        float level = 0.5F + 0.12F * Mth.sin(d.age() * 0.11F) + (d.enraged() ? 0.35F : 0.0F);
        if (d.state() == DuneGuardianEntity.STATE_THRONE) {
            level *= 0.22F;
        } else if (d.state() == DuneGuardianEntity.STATE_DESCEND) {
            // her jewels light up as her eyes open, and blaze as she lands and as she roars
            level *= 0.22F + 0.78F * Mth.clamp((d.stateAge() - DuneGuardianEntity.DESCEND_EYES) / 26.0F, 0.0F, 1.0F);
            level += flare(d.stateAge(), DuneGuardianEntity.DESCEND_FALL, 16.0F) * 0.5F + flare(d.stateAge(), DuneGuardianEntity.DESCEND_ROAR, 16.0F) * 0.7F;
        }
        if (d.state() == DuneGuardianEntity.STATE_AWAKEN) {
            level *= Mth.clamp((d.stateAge() - 18.0F) / 20.0F, 0.0F, 1.0F);
            level += Math.max(0.0F, 1.0F - Math.abs(d.stateAge() - DuneGuardianEntity.AWAKEN_BURST - 2.0F) / 14.0F) * 0.6F;
        }
        if (d.death() >= 0.0F) {
            level *= 1.0F - Mth.clamp((d.death() - 40.0F) / 25.0F, 0.0F, 1.0F);
        }
        return (int) (255.0F * Mth.clamp(level, 0.0F, 1.0F));
    }

    private static float flare(float t, float at, float length) {
        return t < at - 2.0F ? 0.0F : Math.max(0.0F, 1.0F - Math.abs(t - at) / length);
    }

    // --- Trails

    /** The two ends of the blade in her model: how far along it each corner is, found once from its faces. */
    private static Vector3f bladeRoot;
    private static Vector3f bladeTip;
    private static Vector3f tailTip;

    private static void findEnds(BlockbenchMesh mesh) {
        BlockbenchMesh.Bone sword = mesh.bones.get(mesh.bone("espada"));
        Vector3f pivot = new Vector3f(sword.px(), sword.py(), sword.pz());
        bladeTip = farthest(sword, pivot);
        bladeRoot = new Vector3f(pivot).lerp(bladeTip, 0.35F);
        BlockbenchMesh.Bone tail = mesh.bones.get(mesh.bone("ponta_cauda"));
        tailTip = farthest(tail, new Vector3f(tail.px(), tail.py(), tail.pz()));
    }

    private static Vector3f farthest(BlockbenchMesh.Bone bone, Vector3f from) {
        Vector3f best = new Vector3f(from);
        float far = 0.0F;
        float[] q = bone.quads();
        for (int i = 0; i + 4 < q.length; i += 5) {
            float d = from.distanceSquared(q[i], q[i + 1], q[i + 2]);
            if (d > far) {
                far = d;
                best.set(q[i], q[i + 1], q[i + 2]);
            }
        }
        return best;
    }

    private void trail(BlockbenchMesh mesh, MeshAnimation anims, GuardianPose.Doing d, float bodyYaw, PoseStack stack, MultiBufferSource buffers) {
        float t = d.stateAge();
        boolean blade = switch (d.state()) {
            case DuneGuardianEntity.STATE_COMBO_1 -> t > DuneGuardianEntity.COMBO_1_HIT - 4 && t < DuneGuardianEntity.COMBO_1_HIT + 6;
            case DuneGuardianEntity.STATE_COMBO_2 -> t > DuneGuardianEntity.COMBO_2_HIT - 4 && t < DuneGuardianEntity.COMBO_2_HIT + 6;
            case DuneGuardianEntity.STATE_COMBO_3 -> t > DuneGuardianEntity.COMBO_3_HIT - 4 && t < DuneGuardianEntity.COMBO_3_HIT + 6;
            case DuneGuardianEntity.STATE_AWAKEN -> t > 64.0F && t < 80.0F;
            case DuneGuardianEntity.STATE_DESCEND -> t > 88.0F && t < 102.0F || t > 119.0F && t < 138.0F;
            default -> false;
        };
        boolean tail = d.state() == DuneGuardianEntity.STATE_TAIL && t > 9.0F && t < 26.0F;
        if (!blade && !tail) {
            return;
        }
        if (bladeTip == null) {
            findEnds(mesh);
        }
        int bone = mesh.bone(blade ? "espada" : "ponta_cauda");
        int steps = blade ? 32 : 30;
        float each = blade ? 0.11F : 0.25F;
        Vector3f[] root = new Vector3f[steps];
        Vector3f[] tip = new Vector3f[steps];
        for (int i = 0; i < steps; i++) {
            Matrix4f m = mesh.matrices(GuardianPose.pose(mesh, anims, d.back(i * each)))[bone];
            tip[i] = place(m.transformPosition(new Vector3f(blade ? bladeTip : tailTip)), bodyYaw);
            root[i] = blade ? place(m.transformPosition(new Vector3f(bladeRoot)), bodyYaw) : new Vector3f(tip[i]).add(0.0F, 0.4F, 0.0F);
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f pose = stack.last().pose();
        int color = d.enraged() ? EMBER : GOLD;
        for (int i = 0; i < steps - 1; i++) {
            float a = 1.0F - i / (float) (steps - 1);
            float b = 1.0F - (i + 1) / (float) (steps - 1);
            if (tip[i].distanceSquared(tip[i + 1]) < 1.0E-4F) {
                continue;
            }
            band(out, pose, color, root[i], tip[i], tip[i + 1], root[i + 1], a * a * 0.05F, a * a * 0.6F, b * b * 0.6F, b * b * 0.05F);
            // the edge, white
            Vector3f e0 = new Vector3f(tip[i]).lerp(root[i], 0.12F);
            Vector3f e1 = new Vector3f(tip[i + 1]).lerp(root[i + 1], 0.12F);
            band(out, pose, 0xFFF6D8, e0, tip[i], tip[i + 1], e1, 0.0F, a * a, b * b, 0.0F);
        }
    }

    private static void band(VertexConsumer out, Matrix4f m, int c, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, float a0, float a1, float a2, float a3) {
        Light.quad(out, m, c, new float[]{p0.x, p0.y, p0.z, a0}, new float[]{p1.x, p1.y, p1.z, a1}, new float[]{p2.x, p2.y, p2.z, a2}, new float[]{p3.x, p3.y, p3.z, a3});
    }

    /** A point of the model (pixels) where it is drawn, from her feet (blocks). */
    private static Vector3f place(Vector3f p, float bodyYaw) {
        return p.mul(SCALE).rotateY((180.0F - bodyYaw) * Mth.DEG_TO_RAD);
    }

    // --- The ray, the sun, the burst

    private void ray(DuneGuardianEntity entity, BlockbenchMesh mesh, Matrix4f[] mats, float bodyYaw, GuardianPose.Doing d, float partial, PoseStack stack, MultiBufferSource buffers) {
        Vector3f from = place(mats[mesh.bone("cabeca")].transformPosition(new Vector3f(0.0F, 81.0F, -9.5F)), bodyYaw);
        Vec3 aim = entity.shownAim(partial).subtract(entity.getPosition(partial));
        Vector3f to = new Vector3f((float) aim.x, (float) aim.y, (float) aim.z);
        if (entity.getAim().lengthSqr() < 0.01D) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = stack.last().pose();
        float t = d.stateAge();
        boolean burning = t >= DuneGuardianEntity.RAY_AIM;
        float warm = Mth.clamp(t / DuneGuardianEntity.RAY_AIM, 0.0F, 1.0F);
        float end = Mth.clamp((DuneGuardianEntity.RAY_LENGTH - t) / 5.0F, 0.0F, 1.0F);
        float flick = 0.85F + 0.15F * Mth.sin(t * 2.7F);
        if (!burning) {
            // a thread of light: it shows where the ray will fall
            beam(out, m, from, to, 0.02F + 0.03F * warm, 0xFFB040, 0.25F + 0.5F * warm * (Mth.sin(t * 1.6F) > 0.0F ? 1.0F : 0.6F));
        } else {
            float open = Mth.clamp((t - DuneGuardianEntity.RAY_AIM) / 3.0F, 0.0F, 1.0F) * end * flick;
            beam(out, m, from, to, 0.07F * open, 0xFFFFF0, 1.0F);
            beam(out, m, from, to, 0.15F * open, 0xFFC040, 0.6F);
            beam(out, m, from, to, 0.3F * open, 0xFF5A10, 0.28F);
        }
        // the jewel flares, and where it falls the ground does
        star(out, m, from, (burning ? 0.6F : 0.4F * warm) * flick, t, burning ? 0xFFE9A0 : 0xFFB040, burning ? 0.85F : 0.6F * warm);
        stack.pushPose();
        stack.translate(to.x, to.y + 0.03F, to.z);
        Matrix4f g = stack.last().pose();
        if (burning) {
            Light.ring(out, g, 0.02F, 0.0F, 1.1F * flick, 0xFFD060, 0.9F * end, 0.0F);
            Light.wall(out, g, 0.0F, 1.6F * flick, 0.35F, 0.6F, 0xFF8020, 0.5F * end, 0.0F);
        } else {
            Light.ring(out, g, 0.02F, 0.75F, 0.95F, 0xFF7020, 0.2F, 0.8F * warm);
        }
        stack.popPose();
    }

    private static void beam(VertexConsumer out, Matrix4f m, Vector3f a, Vector3f b, float half, int c, float alpha) {
        Vector3f way = new Vector3f(b).sub(a).normalize();
        Vector3f side = new Vector3f(way).cross(0.0F, 1.0F, 0.001F).normalize();
        Vector3f up = new Vector3f(way).cross(side).normalize();
        int n = 6;
        for (int i = 0; i < n; i++) {
            float p = Mth.TWO_PI * i / n;
            float q = Mth.TWO_PI * (i + 1) / n;
            Vector3f u = new Vector3f(side).mul(Mth.cos(p) * half).add(new Vector3f(up).mul(Mth.sin(p) * half));
            Vector3f w = new Vector3f(side).mul(Mth.cos(q) * half).add(new Vector3f(up).mul(Mth.sin(q) * half));
            band(out, m, c, new Vector3f(a).add(u), new Vector3f(a).add(w), new Vector3f(b).add(w), new Vector3f(b).add(u), alpha, alpha, alpha, alpha);
        }
    }

    /** A star of light that always faces the eye. */
    private static void star(VertexConsumer out, Matrix4f m, Vector3f at, float size, float t, int c, float alpha) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = new Vector3f(camera.getLeftVector());
        Vector3f up = new Vector3f(camera.getUpVector());
        for (int i = 0; i < 8; i++) {
            float a = Mth.TWO_PI * i / 8.0F + t * 0.03F;
            float reach = size * (i % 2 == 0 ? 1.0F : 0.55F);
            float w = size * 0.12F;
            Vector3f out1 = new Vector3f(left).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a)));
            Vector3f across = new Vector3f(left).mul(-Mth.sin(a)).add(new Vector3f(up).mul(Mth.cos(a)));
            Vector3f mid = new Vector3f(at).add(new Vector3f(out1).mul(reach * 0.3F));
            band(out, m, c, at, new Vector3f(mid).add(new Vector3f(across).mul(w)), new Vector3f(at).add(new Vector3f(out1).mul(reach)), new Vector3f(mid).sub(new Vector3f(across).mul(w)),
                    alpha, alpha * 0.7F, 0.0F, alpha * 0.7F);
        }
    }

    /** The sun over her: it swells, crowned with rays; then its light falls on everything that is not hidden. */
    private void sun(GuardianPose.Doing d, PoseStack stack, MultiBufferSource buffers) {
        float t = d.stateAge();
        float grown = smooth((t - 10.0F) / (DuneGuardianEntity.SUN_JUDGEMENT - 10.0F));
        float flash = t < DuneGuardianEntity.SUN_JUDGEMENT ? 0.0F : 1.0F;
        float fade = Mth.clamp((DuneGuardianEntity.SUN_LENGTH - t) / 8.0F, 0.0F, 1.0F);
        float size = (0.25F + 1.75F * grown + flash * 0.8F) * fade * (1.0F + 0.04F * Mth.sin(t * 0.9F));
        if (grown <= 0.0F) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Vector3f at = new Vector3f(0.0F, (float) DuneGuardianEntity.SUN_HEIGHT, 0.0F);
        Matrix4f m = stack.last().pose();
        ball(out, stack, at, size * 0.62F, 0xFFF8DC, 1.0F, t * 0.05F);
        ball(out, stack, at, size * 0.8F, 0xFFC040, 0.45F, -t * 0.04F);
        ball(out, stack, at, size * 1.02F, 0xFF6A14, 0.22F, t * 0.03F);
        star(out, m, at, size * 2.6F, t, 0xFFC850, 0.55F * fade);
        star(out, m, at, size * 1.9F, -t * 1.7F + 11.0F, 0xFF8A28, 0.5F * fade);
        // the disc of Ra round it: a ring with its rays
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(Axis.XP.rotationDegrees(14.0F));
        stack.mulPose(Axis.YP.rotation(t * 0.05F));
        Matrix4f r = stack.last().pose();
        Light.ring(out, r, 0.0F, size * 1.3F, size * 1.42F, 0xFFD860, 0.8F * fade, 0.8F * fade);
        for (int i = 0; i < 16; i++) {
            Light.kite(out, r, 0.0F, Mth.TWO_PI * i / 16.0F, size * 1.48F, size * 1.6F, size * (i % 2 == 0 ? 2.2F : 1.85F), size * 0.09F, 0xFFC040, 0.75F * fade);
        }
        stack.popPose();
        if (flash > 0.0F) {
            // shafts pouring down all round
            float k = (t - DuneGuardianEntity.SUN_JUDGEMENT) / (DuneGuardianEntity.SUN_LENGTH - DuneGuardianEntity.SUN_JUDGEMENT);
            for (int i = 0; i < 28; i++) {
                float a = i * 2.39996F + t * 0.02F;
                float far = 5.0F + 13.0F * Mth.frac(i * 0.618F);
                Vector3f to = new Vector3f(Mth.cos(a) * far, -6.0F, Mth.sin(a) * far);
                Vector3f side = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a)).mul(0.5F + 0.9F * Mth.frac(i * 0.37F));
                float alpha = 0.34F * fade * (0.6F + 0.4F * Mth.sin(t * 1.3F + i * 2.0F));
                band(out, m, 0xFFD070, at, at, new Vector3f(to).add(side), new Vector3f(to).sub(side), alpha, alpha, 0.0F, 0.0F);
            }
            Light.ring(out, m, at.y - 0.2F, size + k * 16.0F, size + k * 16.0F + 2.0F, 0xFFE090, 0.0F, 0.5F * (1.0F - k));
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void ball(VertexConsumer out, PoseStack stack, Vector3f at, float r, int c, float alpha, float turn) {
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(Axis.YP.rotation(turn));
        Matrix4f m = stack.last().pose();
        int rows = 6;
        for (int i = 0; i < rows; i++) {
            float p = Mth.PI * i / rows - Mth.HALF_PI;
            float q = Mth.PI * (i + 1) / rows - Mth.HALF_PI;
            for (int k = 0; k < 12; k++) {
                float a = Mth.TWO_PI * k / 12.0F;
                float b = Mth.TWO_PI * (k + 1) / 12.0F;
                // (its near side only: the far one would burn through)
                Light.v(out, m, Mth.cos(a) * Mth.cos(p) * r, Mth.sin(p) * r, Mth.sin(a) * Mth.cos(p) * r, c, alpha);
                Light.v(out, m, Mth.cos(a) * Mth.cos(q) * r, Mth.sin(q) * r, Mth.sin(a) * Mth.cos(q) * r, c, alpha);
                Light.v(out, m, Mth.cos(b) * Mth.cos(q) * r, Mth.sin(q) * r, Mth.sin(b) * Mth.cos(q) * r, c, alpha);
                Light.v(out, m, Mth.cos(b) * Mth.cos(p) * r, Mth.sin(p) * r, Mth.sin(b) * Mth.cos(p) * r, c, alpha);
            }
        }
        stack.popPose();
    }

    /** Her awakening: a seal of light under her, and the ring and shafts of the burst. */
    private void burst(GuardianPose.Doing d, PoseStack stack, MultiBufferSource buffers) {
        float t = d.stateAge() + (d.state() == DuneGuardianEntity.STATE_ENRAGE ? DuneGuardianEntity.ENRAGE_FROM : 0.0F);
        if (d.state() == DuneGuardianEntity.STATE_DESCEND) {
            // the seal opens under her as she lands, and bursts as she roars
            t = d.stateAge() < DuneGuardianEntity.DESCEND_FALL ? -1.0F : 14.0F + (d.stateAge() - DuneGuardianEntity.DESCEND_FALL);
            if (t < 0.0F) {
                return;
            }
        }
        int c = d.state() == DuneGuardianEntity.STATE_ENRAGE || d.enraged() ? 0xFF6420 : 0xFFD257;
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = stack.last().pose();
        float seal = smooth(t / 30.0F) * (1.0F - smooth((t - DuneGuardianEntity.AWAKEN_BURST) / 24.0F));
        if (seal > 0.01F) {
            SandworkRenderer.seal(out, stack, 3.4F * smooth(t / 24.0F) + 0.3F, t, c, seal, Mth.clamp(t / DuneGuardianEntity.AWAKEN_BURST, 0.0F, 1.0F));
        }
        float since = t - DuneGuardianEntity.AWAKEN_BURST;
        if (since > -2.0F && since < 26.0F) {
            float k = Mth.clamp((since + 2.0F) / 28.0F, 0.0F, 1.0F);
            Light.wall(out, m, 0.0F, 14.0F, 1.2F + k * 2.0F, 0.9F + k * 2.6F, c, 0.6F * (1.0F - k), 0.0F);
            Light.wall(out, m, 0.0F, 14.0F, 0.6F, 0.5F, 0xFFF4D0, 0.8F * (1.0F - k) * (1.0F - k), 0.0F);
            for (int i = 0; i < 14; i++) {
                float a = i * 2.39996F;
                float up = 0.15F + 1.1F * Mth.frac(i * 0.618F);
                float reach = (3.0F + 6.0F * Mth.frac(i * 0.37F)) * smooth(k * 3.0F);
                Vector3f from = new Vector3f(0.0F, 1.15F, 0.0F);
                Vector3f to = new Vector3f(Mth.cos(a) * Mth.cos(up), Mth.sin(up), Mth.sin(a) * Mth.cos(up)).mul(reach).add(from);
                Vector3f side = new Vector3f(-Mth.sin(a), 0.0F, Mth.cos(a)).mul(0.35F);
                float alpha = 0.55F * (1.0F - k);
                band(out, m, c, from, from, new Vector3f(to).add(side), new Vector3f(to).sub(side), alpha, alpha, 0.0F, 0.0F);
            }
        }
    }

    /** The streak of light she falls in. */
    private void falling(DuneGuardianEntity entity, float partial, PoseStack stack, MultiBufferSource buffers) {
        Vec3 way = entity.getPosition(1.0F).subtract(entity.getPosition(0.0F));
        if (way.lengthSqr() < 0.04D) {
            return;
        }
        Vec3 back = way.normalize().scale(-Math.min(9.0D, way.length() * 5.0D));
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = stack.last().pose();
        Vector3f side = new Vector3f((float) back.x, (float) back.y, (float) back.z).cross(0.0F, 1.0F, 0.01F).normalize();
        Vector3f up = new Vector3f((float) back.x, (float) back.y, (float) back.z).cross(side).normalize();
        for (int i = 0; i < 10; i++) {
            float a = Mth.TWO_PI * i / 10.0F;
            Vector3f o = new Vector3f(side).mul(Mth.cos(a) * 0.5F).add(new Vector3f(up).mul(Mth.sin(a) * 0.5F)).add(0.0F, 0.9F, 0.0F);
            Vector3f w = new Vector3f(side).mul(0.1F);
            Vector3f far = new Vector3f(o).mul(0.6F).add((float) back.x, (float) back.y + 0.35F, (float) back.z);
            band(out, m, i % 2 == 0 ? 0xFFF2C0 : entity.isEnraged() ? EMBER : GOLD, new Vector3f(o).sub(w), new Vector3f(o).add(w), far, far, 0.7F, 0.7F, 0.0F, 0.0F);
        }
    }
}
