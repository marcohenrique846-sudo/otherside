package com.marco.otherside.client.colossus;

import com.marco.otherside.colossus.ColossusMaterial;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** 1.79.0: the colossus made coarse, {@link #STEP} cells to a block, for its small picture. */
final class ColossusPicture {

    private static final int STEP = 5;

    private record Face(float[] corners, Direction d, ColossusMaterial material) {
    }

    private static final Map<ColossusShape, List<Face>> COARSE = new IdentityHashMap<>();

    private ColossusPicture() {
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, double time, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
        Matrix4d[] local = ColossusParts.local(time);
        Map<ColossusMaterial, TextureAtlasSprite> sprites = new java.util.EnumMap<>(ColossusMaterial.class);
        for (int i = 0; i < ColossusParts.COUNT; i++) {
            ColossusShape shape = ColossusParts.shape(i);
            pose.pushPose();
            pose.mulPose(new Matrix4f().set(local[i].get(new float[16])));
            PoseStack.Pose p = pose.last();
            for (Face face : COARSE.computeIfAbsent(shape, ColossusPicture::coarse)) {
                TextureAtlasSprite t = sprites.computeIfAbsent(face.material(), m -> Minecraft.getInstance()
                        .getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/"
                                + (m == ColossusMaterial.GRASS ? m.top : m.side))));
                boolean shines = face.material().glows() || face.material() == ColossusMaterial.RUNE;
                int color = 0xFF000000 | (face.material() == ColossusMaterial.RUNE ? 0x9FE8F4 : face.material().tint);
                float[] c = face.corners();
                float[] u = {t.getU0(), t.getU0(), t.getU1(), t.getU1()};
                float[] v = {t.getV0(), t.getV1(), t.getV1(), t.getV0()};
                for (int n = 0; n < 4; n++) {
                    out.addVertex(p, c[n * 3], c[n * 3 + 1], c[n * 3 + 2]).setColor(color).setUv(u[n], v[n])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(shines ? LightTexture.FULL_BRIGHT : light)
                            .setNormal(p, face.d().getStepX(), face.d().getStepY(), face.d().getStepZ());
                }
            }
            pose.popPose();
        }
    }

    private static List<Face> coarse(ColossusShape s) {
        int x0 = Math.floorDiv(s.minX, STEP);
        int y0 = Math.floorDiv(s.minY, STEP);
        int z0 = Math.floorDiv(s.minZ, STEP);
        int nx = Math.floorDiv(s.maxX, STEP) - x0 + 1;
        int ny = Math.floorDiv(s.maxY, STEP) - y0 + 1;
        int nz = Math.floorDiv(s.maxZ, STEP) - z0 + 1;
        ColossusMaterial[][][] cells = new ColossusMaterial[nx][ny][nz];
        int[] count = new int[ColossusMaterial.values().length];
        for (int a = 0; a < nx; a++) {
            for (int b = 0; b < ny; b++) {
                for (int c = 0; c < nz; c++) {
                    java.util.Arrays.fill(count, 0);
                    int filled = 0;
                    ColossusMaterial main = null;
                    int most = 0;
                    for (int x = (a + x0) * STEP; x < (a + x0 + 1) * STEP; x++) {
                        for (int y = (b + y0) * STEP; y < (b + y0 + 1) * STEP; y++) {
                            for (int z = (c + z0) * STEP; z < (c + z0 + 1) * STEP; z++) {
                                ColossusMaterial m = s.get(x, y, z);
                                if (m == null || !m.solid()) {
                                    continue;
                                }
                                filled++;
                                if (!s.buried(x, y, z)) {
                                    // (the eyes and runes show through the stone about them)
                                    int weight = m == ColossusMaterial.EYE ? 6 : m == ColossusMaterial.RUNE ? 2 : 1;
                                    count[m.ordinal()] += weight;
                                    if (count[m.ordinal()] > most) {
                                        most = count[m.ordinal()];
                                        main = m;
                                    }
                                }
                            }
                        }
                    }
                    if (filled > STEP * STEP * STEP / 5) {
                        cells[a][b][c] = main == null ? ColossusMaterial.TUFF : main;
                    }
                }
            }
        }
        List<Face> out = new ArrayList<>();
        for (int a = 0; a < nx; a++) {
            for (int b = 0; b < ny; b++) {
                for (int c = 0; c < nz; c++) {
                    if (cells[a][b][c] == null) {
                        continue;
                    }
                    for (Direction d : Direction.values()) {
                        int i = a + d.getStepX();
                        int j = b + d.getStepY();
                        int k = c + d.getStepZ();
                        if (i >= 0 && j >= 0 && k >= 0 && i < nx && j < ny && k < nz && cells[i][j][k] != null) {
                            continue;
                        }
                        float x = (a + x0) * STEP;
                        float y = (b + y0) * STEP;
                        float z = (c + z0) * STEP;
                        out.add(new Face(ColossusMesh.corners(d, x, y, z, x + STEP, y + STEP, z + STEP), d, cells[a][b][c]));
                    }
                }
            }
        }
        return out;
    }
}
