package com.marco.otherside.client.colossus;

import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusShape;
import com.marco.otherside.colossus.ColossusWalk;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * 1.79.0: the shadow the colossus lays on the ground under its misty sky: a broad soft one as wide as its bulk, following
 * the lie of the land, and a darker round one under each foot, fading as the foot lifts.
 */
public final class ColossusShadow {

    /** Off only for the demo, which takes a picture without it to tell it works. */
    public static boolean hidden;

    private static final int CELL = 6;
    private static final int MIN_U = -108;
    private static final int MIN_V = -216;
    private static final int N_U = 37;
    private static final int N_V = 70;
    private static final float DARK = 0.6F;

    /** How much of the sky the colossus hides over each corner of the grid. */
    private static float[][] mask;
    private static final Long2IntOpenHashMap HEIGHTS = new Long2IntOpenHashMap();
    private static long looked;

    private ColossusShadow() {
    }

    private static void cover(boolean[][] filled, ColossusShape shape, Vec3 at) {
        for (int x = shape.minX; x <= shape.maxX; x++) {
            for (int z = shape.minZ; z <= shape.maxZ; z++) {
                int i = (int) (x + at.x - MIN_U) / CELL;
                int j = (int) (z + at.z - MIN_V) / CELL;
                if (i < 0 || j < 0 || i >= N_U || j >= N_V || filled[i][j]) {
                    continue;
                }
                for (int y = shape.minY; y <= shape.maxY; y++) {
                    if (shape.solid(x, y, z)) {
                        filled[i][j] = true;
                        break;
                    }
                }
            }
        }
    }

    private static float[][] mask() {
        if (mask == null) {
            boolean[][] filled = new boolean[N_U][N_V];
            cover(filled, ColossusParts.shape(ColossusParts.BODY), Vec3.ZERO);
            cover(filled, ColossusParts.shape(ColossusParts.HEAD), ColossusParts.NECK);
            cover(filled, ColossusParts.shape(ColossusParts.TAIL), ColossusParts.TAIL_ROOT);
            float[][] soft = new float[N_U][N_V];
            for (int i = 1; i < N_U - 1; i++) {
                for (int j = 1; j < N_V - 1; j++) {
                    float sum = 0.0F;
                    for (int a = -3; a <= 3; a++) {
                        for (int b = -3; b <= 3; b++) {
                            int x = Mth.clamp(i + a, 0, N_U - 1);
                            int y = Mth.clamp(j + b, 0, N_V - 1);
                            sum += filled[x][y] ? 1.0F : 0.0F;
                        }
                    }
                    soft[i][j] = sum / 49.0F;
                }
            }
            mask = soft;
        }
        return mask;
    }

    /** The ground there: the lowest about the spot, so the shadow lies on the land and not in points over the trees. */
    private static float height(ClientLevel level, double x, double z) {
        float low = Float.NaN;
        for (int[] by : new int[][]{{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            float here = top(level, Mth.floor(x) + by[0], Mth.floor(z) + by[1]);
            if (!Float.isNaN(here) && !(here >= low)) {
                low = here;
            }
        }
        return low;
    }

    private static float top(ClientLevel level, int ix, int iz) {
        long key = BlockPos.asLong(ix, 0, iz);
        int known = HEIGHTS.getOrDefault(key, Integer.MIN_VALUE);
        if (known == Integer.MIN_VALUE) {
            if (!level.hasChunk(ix >> 4, iz >> 4)) {
                return Float.NaN;
            }
            // (of the maps of heights the client is told only this one fits)
            known = level.getHeight(Heightmap.Types.MOTION_BLOCKING, ix, iz);
            HEIGHTS.put(key, known);
        }
        return known <= level.getMinBuildHeight() || known > ColossusWalk.GROUND + 40 ? Float.NaN : known + 0.18F;
    }

    static void render(RenderLevelStageEvent event, ColossusWalk.Frame frame, double time) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || hidden) {
            return;
        }
        if (level.getGameTime() - looked > 200L || level.getGameTime() < looked) {
            looked = level.getGameTime();
            HEIGHTS.clear();
        }
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
        PoseStack.Pose pose = event.getPoseStack().last();
        float[][] soft = mask();
        // (the grid snapped to the ground would crawl; it goes with the colossus instead, its heights looked up anew)
        Vec3[][] corner = new Vec3[N_U][N_V];
        float[][] alpha = new float[N_U][N_V];
        for (int i = 0; i < N_U; i++) {
            for (int j = 0; j < N_V; j++) {
                if (soft[i][j] <= 0.01F) {
                    continue;
                }
                Vec3 at = frame.toWorld(MIN_U + (i + 0.5D) * CELL, 0.0D, MIN_V + (j + 0.5D) * CELL);
                float far = (float) Math.hypot(at.x - camera.x, at.z - camera.z);
                float fade = 1.0F - Mth.clamp((far - 220.0F) / 260.0F, 0.0F, 1.0F);
                alpha[i][j] = soft[i][j] * DARK * fade;
            }
        }
        for (int i = 0; i < N_U - 1; i++) {
            for (int j = 0; j < N_V - 1; j++) {
                if (alpha[i][j] + alpha[i + 1][j] + alpha[i][j + 1] + alpha[i + 1][j + 1] <= 0.02F) {
                    continue;
                }
                int[][] four = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                boolean all = true;
                for (int[] c : four) {
                    if (corner[c[0]][c[1]] == null) {
                        Vec3 at = frame.toWorld(MIN_U + (c[0] + 0.5D) * CELL, 0.0D, MIN_V + (c[1] + 0.5D) * CELL);
                        float y = height(level, at.x, at.z);
                        corner[c[0]][c[1]] = new Vec3(at.x, y, at.z);
                    }
                    all &= !Double.isNaN(corner[c[0]][c[1]].y);
                }
                if (!all) {
                    continue;
                }
                for (int[] c : four) {
                    Vec3 at = corner[c[0]][c[1]];
                    out.addVertex(pose, (float) (at.x - camera.x), (float) (at.y - camera.y), (float) (at.z - camera.z))
                            .setColor(0.02F, 0.03F, 0.04F, alpha[c[0]][c[1]]);
                }
            }
        }
        // under each foot
        for (ColossusWalk.Leg leg : ColossusWalk.Leg.values()) {
            Vec3 foot = ColossusWalk.foot(leg, time);
            float up = (float) Mth.clamp((foot.y - ColossusWalk.GROUND) / ColossusWalk.LIFT, 0.0D, 1.0D);
            float dark = 0.62F * (1.0F - up * 0.75F);
            float wide = 34.0F + up * 8.0F;
            for (int i = 0; i < 20; i++) {
                disc(out, pose, level, camera, foot, i * Mth.TWO_PI / 20.0F, (i + 1) * Mth.TWO_PI / 20.0F, 0.0F, wide * 0.55F, dark, dark);
                disc(out, pose, level, camera, foot, i * Mth.TWO_PI / 20.0F, (i + 1) * Mth.TWO_PI / 20.0F, wide * 0.55F, wide, dark, 0.0F);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void disc(VertexConsumer out, PoseStack.Pose pose, ClientLevel level, Vec3 camera, Vec3 middle, float a, float b,
                             float inner, float outer, float darkIn, float darkOut) {
        float[][] four = {{a, inner, darkIn}, {b, inner, darkIn}, {b, outer, darkOut}, {a, outer, darkOut}};
        float[] y = new float[4];
        double[][] at = new double[4][];
        for (int i = 0; i < 4; i++) {
            double x = middle.x + Mth.cos(four[i][0]) * four[i][1];
            double z = middle.z + Mth.sin(four[i][0]) * four[i][1];
            y[i] = height(level, x, z);
            if (Float.isNaN(y[i])) {
                return;
            }
            at[i] = new double[]{x, z};
        }
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, (float) (at[i][0] - camera.x), (float) (y[i] + 0.04F - camera.y), (float) (at[i][1] - camera.z))
                    .setColor(0.02F, 0.03F, 0.04F, four[i][2]);
        }
    }
}
