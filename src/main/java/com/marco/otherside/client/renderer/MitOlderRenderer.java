package com.marco.otherside.client.renderer;

import com.marco.otherside.OtherSide;
import com.marco.otherside.client.model.BlockbenchMesh;
import com.marco.otherside.client.model.MeshAnimation;
import com.marco.otherside.entity.MitOlderEntity;
import com.marco.otherside.world.AtlasRite;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

/**
 * 1.91.0: the older Mit, from her Blockbench model ({@code mesh/mit_older.json}, made by {@code tools/mit_adult}): she stands
 * ("parada"), her lips move while she talks ("falar") and she works the change of an atlas ("melhorar"), one eased into the
 * other. During that the book itself is drawn here, in her own space, where {@link AtlasRite#book} says: the Star Atlas's
 * jointed mesh, opening at its spine, its leaves turning, then the Radiant Atlas's; with the light that pours from it and the
 * hidden leaves that rise round the key.
 */
public class MitOlderRenderer extends EntityRenderer<MitOlderEntity> {

    public static final ResourceLocation TEXTURE = rl("textures/entity/mit_older.png");
    public static final ResourceLocation MESH = rl("mit_older");
    public static final ResourceLocation STAR = rl("star_atlas");
    public static final ResourceLocation RADIANT = rl("radiant_atlas");
    /** One pixel of her model in blocks: about 1.95 to the top of her hair. */
    public static final float SCALE = 0.0325F * com.marco.otherside.entity.MitOlderEntity.GROWN;
    /** Ticks of easing into and out of the rite's animation. */
    private static final float EASE = 5.0F;
    private static final int LEAVES = 6;

    public MitOlderRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.4F;
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    @Override
    public ResourceLocation getTextureLocation(MitOlderEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(MitOlderEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        BlockbenchMesh mesh = BlockbenchMesh.get(MESH);
        if (mesh != null) {
            float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
            float headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - bodyYaw);
            float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            float age = entity.tickCount + partial;
            boolean screen = GlowRenderTypes.inScreen();
            if (screen) {
                // in her portrait she follows the mouse with less of a turn: her square head would show its chin
                headYaw *= 0.6F;
                pitch *= 0.35F;
            }
            float rite = entity.inRite() && !screen ? entity.riteTicks() + partial : -1.0F;
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            stack.scale(SCALE, SCALE, SCALE);
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            // her sheets are shaded by hand: every face lit alike, never quite in the dark; and, as her younger self, in her own
            // colours whatever the light (the grotto's lanterns turned her blue jacket yellow)
            boolean own = !screen && ownColours();
            RenderType skin = own ? GlowRenderTypes.glowingOneSided(TEXTURE) : RenderType.entityCutout(TEXTURE);
            int color = own ? GlowRenderTypes.color() : -1;
            int lit = screen ? LightTexture.FULL_BRIGHT : LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light));
            var mats = mesh.matrices(pose(mesh, age, headYaw, pitch, entity.talkTicks() > 0 ? entity.talkTicks() - partial : 0.0F, rite));
            mesh.draw(stack, buffers.getBuffer(skin), mats, null, false, lit, overlay, color, 1.0F);
            if (!com.marco.otherside.client.CinematicShader.irisShadowPass()) {
                // her halo shines
                mesh.draw(stack, buffers.getBuffer(skin), mats, null, true, LightTexture.FULL_BRIGHT, overlay, color, 1.0F);
                if (rite >= 0.0F) {
                    this.book(entity, rite, partial, bodyYaw, stack, buffers, lit);
                }
            }
            stack.popPose();
        }
        super.render(entity, yaw, partial, stack, buffers, light);
    }

    /** Her pose at {@code age} ticks; {@code talk}: ticks of talking left; {@code rite}: ticks into the atlas's change (-1: not in it). */
    public static BlockbenchMesh.Pose pose(BlockbenchMesh mesh, float age, float headYaw, float pitch, float talk, float rite) {
        BlockbenchMesh.Pose p = mesh.pose();
        MeshAnimation anims = MeshAnimation.get(MESH);
        float work = rite < 0.0F ? 0.0F : AtlasRite.smooth(rite / EASE) * (1.0F - AtlasRite.smooth((rite - AtlasRite.LENGTH + EASE) / EASE));
        MeshAnimation.Clip idle = anims.clip("parada");
        MeshAnimation.Clip change = anims.clip("melhorar");
        MeshAnimation.Clip speak = anims.clip("falar");
        if (idle != null) {
            idle.apply(mesh, p, age, 1.0F - work);
        }
        if (change != null && work > 0.0F) {
            change.apply(mesh, p, rite, work);
        }
        if (speak != null && talk > 0.0F && work == 0.0F) {
            speak.apply(mesh, p, age, Math.min(1.0F, talk / 6.0F));
        }
        float yaw = Mth.clamp(headYaw, -60.0F, 60.0F) * Mth.DEG_TO_RAD * (1.0F - work);
        float look = Mth.clamp(pitch, -35.0F, 35.0F) * Mth.DEG_TO_RAD * (1.0F - work);
        p.rotate(mesh.bone("pescoco"), -look * 0.3F, -yaw * 0.3F, 0.0F);
        p.rotate(mesh.bone("cabeca"), -look * 0.7F, -yaw * 0.7F, 0.0F);
        return p;
    }

    // --- The book

    private void book(MitOlderEntity entity, float rite, float partial, float bodyYaw, PoseStack stack, MultiBufferSource buffers, int light) {
        float t = rite / 20.0F;
        // the giver's hand, in her pixels
        float px = -8.0F;
        float py = 36.0F;
        float pz = -86.0F;
        Entity giver = entity.level().getEntity(entity.riteFor());
        if (giver != null) {
            var d = giver.getPosition(partial).subtract(entity.getPosition(partial)).yRot(bodyYaw * Mth.DEG_TO_RAD);
            // (turned back by her yaw she faces +z: in her model -z, and her right, -x, is the model's +x)
            px = (float) -d.x / SCALE - 9.0F;
            py = (float) d.y / SCALE + 34.0F;
            pz = (float) -d.z / SCALE + 10.0F;
        }
        AtlasRite.Book book = AtlasRite.book(t, px, py, pz);
        if (!book.shown()) {
            return;
        }
        boolean radiant = t >= AtlasRite.FLASH;
        ResourceLocation id = radiant ? RADIANT : STAR;
        BlockbenchMesh mesh = BlockbenchMesh.get(id);
        if (mesh == null) {
            return;
        }
        stack.pushPose();
        stack.translate(book.x(), book.y(), book.z());
        stack.mulPose(Axis.YP.rotationDegrees(book.turn()));
        stack.mulPose(Axis.XP.rotationDegrees(-90.0F + book.upright()));
        stack.scale(book.size(), book.size(), book.size());
        // held by its middle while shut, by its gutter once open
        stack.translate(-Mth.lerp(book.open(), 8.1F, 2.0F), -8.0F, -7.5F);
        this.drawBook(mesh, id, bookPose(mesh, book.open(), t), t, stack, buffers, radiant || t > AtlasRite.TURN ? LightTexture.FULL_BRIGHT : light);
        stack.popPose();
        this.light(t, book, stack, buffers);
        this.loose(t, book, stack, buffers);
        this.motes(t, book, stack, buffers);
    }

    /** Motes of light rising in a slow coil out of the open book, and thrown wide by the burst (small: they never hide her). */
    private void motes(float t, AtlasRite.Book book, PoseStack stack, MultiBufferSource buffers) {
        float shown = AtlasRite.window(t, 3.8F, 5.0F, 10.0F, 11.2F);
        if (shown <= 0.01F) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = stack.last().pose();
        float since = t - AtlasRite.FLASH;
        for (int k = 0; k < 64; k++) {
            float seed = Mth.frac(k * 0.61803F);
            float other = Mth.frac(k * 0.75488F + 0.3F);
            float life = Mth.frac(t * (0.22F + other * 0.2F) + seed);
            float a = k * 2.4F + life * 3.2F;
            float r = 3.0F + other * 8.0F * (0.4F + life);
            float x = book.x() + Mth.cos(a) * r;
            float y = book.y() + 1.0F + life * (14.0F + 12.0F * seed);
            float z = book.z() + Mth.sin(a) * r * 0.8F;
            float alpha = Mth.sin(life * Mth.PI) * shown;
            if (since > 0.0F && k % 2 == 0) {
                float far = 46.0F * (1.0F - 1.0F / (1.0F + since * 2.2F));
                float up = 0.3F + seed * 1.2F;
                x = book.x() + Mth.cos(a) * far * (0.4F + other);
                z = book.z() + Mth.sin(a) * far * (0.4F + other);
                y = book.y() + far * up * 0.6F - since * since * 2.2F;
                alpha = Mth.clamp(1.6F - since * 0.75F, 0.0F, 1.0F);
            }
            float s = (0.24F + 0.3F * other) * (0.75F + 0.25F * Mth.sin(t * 9.0F + k));
            int c = k % 3 == 0 ? 0xFFE6B4 : color(seed, t);
            for (int turn = 0; turn < 2; turn++) {
                float dx = turn == 0 ? s : 0.0F;
                float dz = turn == 0 ? 0.0F : s;
                v(vc, m, x - dx, y, z - dz, c, alpha);
                v(vc, m, x, y - s * 1.6F, z, c, alpha);
                v(vc, m, x + dx, y, z + dz, c, alpha);
                v(vc, m, x, y + s * 1.6F, z, c, alpha);
            }
        }
    }

    /** The book {@code open} by so much (0..1): the cover and the front leaves swung over, the spine lying under them. */
    public static BlockbenchMesh.Pose bookPose(BlockbenchMesh mesh, float open, float t) {
        BlockbenchMesh.Pose p = mesh.pose();
        p.rotate(mesh.bone("capa"), 0.0F, -Mth.PI * open, 0.0F);
        p.rotate(mesh.bone("folhas_E"), 0.0F, -Mth.PI * AtlasRite.smooth(open * 1.15F - 0.15F), 0.0F);
        p.rotate(mesh.bone("lombada"), 0.0F, -Mth.HALF_PI * open, 0.0F);
        p.move(mesh.bone("lombada"), 0.0F, 0.0F, -3.0F * open);
        for (int k = 1; k <= LEAVES; k++) {
            // leaves turning over, one after another: a few as it opens, a rush of them once the key has turned
            float slow = Mth.clamp((t - 4.35F - k * 0.22F) / 0.7F, 0.0F, 1.0F);
            float over = AtlasRite.smooth(slow);
            if (t > AtlasRite.TURN) {
                float rush = (t - AtlasRite.TURN) * 2.6F + k / (float) LEAVES;
                over = t < 8.8F ? AtlasRite.smooth(rush - Mth.floor(rush)) : 1.0F;
            }
            p.rotate(mesh.bone("folha_" + k), 0.0F, -Mth.PI * Math.min(open, 0.01F + 0.98F * over), 0.0F);
        }
        return p;
    }

    /** The book is drawn in its own colours too (the packs' warm light washed its pearl yellow). */
    private static RenderType paper(ResourceLocation texture) {
        return ownColours() ? GlowRenderTypes.glowing(texture) : RenderType.entityCutoutNoCull(texture);
    }

    private static int paperColor() {
        return ownColours() ? GlowRenderTypes.color() : -1;
    }

    /** Whether things can be drawn unlit in the world: without a shader pack, or under the mod's own. */
    private static boolean ownColours() {
        return !com.marco.otherside.client.CinematicShader.irisShaders() || com.marco.otherside.client.OtherSideShaderPack.inUse();
    }

    private void drawBook(BlockbenchMesh mesh, ResourceLocation id, BlockbenchMesh.Pose pose, float t, PoseStack stack, MultiBufferSource buffers, int light) {
        ResourceLocation texture = id.withPath(s -> "textures/item/" + s + ".png");
        boolean[] hidden = new boolean[mesh.bones.size()];
        for (int k = 1; k <= LEAVES; k++) {
            int b = mesh.bone("folha_" + k);
            if (b >= 0) {
                hidden[b] = t < 4.3F || t > 9.0F;
            }
        }
        Matrix4f[] mats = mesh.matrices(pose);
        mesh.draw(stack, buffers.getBuffer(paper(texture)), mats, hidden, false, light, OverlayTexture.NO_OVERLAY, paperColor(), 0.55F);
        mesh.draw(stack, buffers.getBuffer(RenderType.eyes(id.withPath(s -> "textures/item/" + s + "_glow.png"))), mats, hidden, true, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, -1, 1.0F);
    }

    /** The hidden leaves: they rise out of the book as the key turns, wheel round it in a widening coil and fold back in. */
    private void loose(float t, AtlasRite.Book book, PoseStack stack, MultiBufferSource buffers) {
        float out = AtlasRite.window(t, 5.2F, 7.6F, 8.3F, 9.2F);
        if (out <= 0.01F) {
            return;
        }
        BlockbenchMesh mesh = BlockbenchMesh.get(RADIANT);
        if (mesh == null) {
            return;
        }
        VertexConsumer paper = buffers.getBuffer(paper(RADIANT.withPath(s -> "textures/item/" + s + ".png")));
        for (int k = 0; k < 10; k++) {
            int bone = mesh.bone("folha_" + (k % LEAVES + 1));
            float mine = AtlasRite.smooth(out * 1.6F - k * 0.06F);
            if (bone < 0 || mine <= 0.01F) {
                continue;
            }
            float a = k * Mth.TWO_PI / 10.0F * 3.0F + t * 1.5F;
            float far = 6.0F + (13.0F + (k % 3) * 3.0F) * mine;
            float up = 3.0F + (k * 2.6F - 4.0F) * mine + Mth.sin(t * 2.3F + k * 1.9F) * 1.6F;
            stack.pushPose();
            stack.translate(book.x() + Mth.cos(a) * far, book.y() + up, book.z() + Mth.sin(a) * far * 0.8F);
            stack.mulPose(Axis.YP.rotation(-a + Mth.HALF_PI));
            stack.mulPose(Axis.XP.rotation(-0.5F + 0.35F * Mth.sin(t * 3.1F + k)));
            stack.mulPose(Axis.ZP.rotation(0.3F * Mth.sin(t * 2.2F + k * 2.0F)));
            float s = 0.36F * mine;
            stack.scale(s, s, s);
            stack.translate(-6.0F, 0.0F, 0.0F);
            mesh.drawLoose(stack, paper, bone, false, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, paperColor());
            stack.popPose();
        }
    }

    /** Light: a well of it over the open leaves, rays that turn, and the burst when the key has turned. */
    private void light(float t, AtlasRite.Book book, PoseStack stack, MultiBufferSource buffers) {
        float glow = book.open() * (0.45F + 0.55F * AtlasRite.smooth((t - 5.0F) / 2.4F));
        float burst = AtlasRite.window(t, AtlasRite.TURN, AtlasRite.FLASH, AtlasRite.FLASH + 0.1F, AtlasRite.FLASH + 1.0F);
        if (glow <= 0.01F && burst <= 0.01F) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        stack.pushPose();
        stack.translate(book.x(), book.y() + 0.3F, book.z());
        Matrix4f m = stack.last().pose();
        // the well: a ring of walls of light, wide above and fading upward
        int sides = 20;
        for (int k = 0; k < sides; k++) {
            float a0 = k * Mth.TWO_PI / sides;
            float a1 = (k + 1) * Mth.TWO_PI / sides;
            float h = 13.0F + 4.0F * Mth.sin(t * 3.0F + k * 1.7F) + burst * 26.0F;
            wall(vc, m, a0, a1, 5.0F, 8.5F + burst * 8.0F, h, color(k / (float) sides, t), glow * 0.13F + burst * 0.22F);
        }
        // rays fanning out of the gutter
        for (int k = 0; k < 12; k++) {
            float a = k * Mth.TWO_PI / 12.0F + t * 0.55F * ((k & 1) == 0 ? 1.0F : -0.7F);
            float lean = 0.35F + 0.25F * Mth.sin(t * 0.9F + k * 2.1F);
            float reach = (16.0F + 5.0F * Mth.sin(t * 1.7F + k)) * glow + burst * 34.0F;
            ray(vc, m, a, lean, reach, 0.6F + burst * 1.4F, color(k / 12.0F, t), glow * 0.22F + burst * 0.4F);
        }
        if (burst > 0.01F) {
            // the ring that rolls out over the floor of the air
            float k = AtlasRite.smooth((t - AtlasRite.FLASH) / 0.9F);
            for (int i = 0; i < 40; i++) {
                float a0 = i * Mth.TWO_PI / 40.0F;
                float a1 = (i + 1) * Mth.TWO_PI / 40.0F;
                float r = 6.0F + 60.0F * k;
                flat(vc, m, a0, a1, r, r + 7.0F, 0xFFE8B0, burst * 0.45F);
            }
        }
        stack.popPose();
    }

    /** The aurora's colours, round the ring and with time. */
    private static int color(float k, float t) {
        float w = 0.5F + 0.5F * Mth.sin(k * Mth.TWO_PI * 2.0F + t * 1.3F);
        int r = (int) Mth.lerp(w, 120, 255);
        int g = (int) Mth.lerp(w, 230, 190);
        return r << 16 | g << 8 | 255;
    }

    private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, int c, float a) {
        vc.addVertex(m, x, y, z).setColor(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (Mth.clamp(a, 0.0F, 1.0F) * 255.0F));
    }

    private static void wall(VertexConsumer vc, Matrix4f m, float a0, float a1, float r0, float r1, float h, int c, float a) {
        v(vc, m, Mth.cos(a0) * r0, 0, Mth.sin(a0) * r0, c, a);
        v(vc, m, Mth.cos(a1) * r0, 0, Mth.sin(a1) * r0, c, a);
        v(vc, m, Mth.cos(a1) * r1, h, Mth.sin(a1) * r1, c, 0.0F);
        v(vc, m, Mth.cos(a0) * r1, h, Mth.sin(a0) * r1, c, 0.0F);
    }

    private static void ray(VertexConsumer vc, Matrix4f m, float a, float lean, float reach, float half, int c, float alpha) {
        float x = Mth.cos(a) * Mth.sin(lean);
        float z = Mth.sin(a) * Mth.sin(lean);
        float y = Mth.cos(lean);
        float sx = -Mth.sin(a) * half;
        float sz = Mth.cos(a) * half;
        v(vc, m, -sx * 0.4F, 0, -sz * 0.4F, c, alpha);
        v(vc, m, sx * 0.4F, 0, sz * 0.4F, c, alpha);
        v(vc, m, x * reach + sx * 2.4F, y * reach, z * reach + sz * 2.4F, c, 0.0F);
        v(vc, m, x * reach - sx * 2.4F, y * reach, z * reach - sz * 2.4F, c, 0.0F);
    }

    private static void flat(VertexConsumer vc, Matrix4f m, float a0, float a1, float r0, float r1, int c, float a) {
        v(vc, m, Mth.cos(a0) * r0, 0, Mth.sin(a0) * r0, c, 0.0F);
        v(vc, m, Mth.cos(a1) * r0, 0, Mth.sin(a1) * r0, c, 0.0F);
        v(vc, m, Mth.cos(a1) * r1, 0, Mth.sin(a1) * r1, c, a);
        v(vc, m, Mth.cos(a0) * r1, 0, Mth.sin(a0) * r1, c, a);
    }
}
