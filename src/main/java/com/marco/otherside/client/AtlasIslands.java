package com.marco.otherside.client;

import com.marco.otherside.world.StarAtlas.Place;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.71.0 (models in {@link AtlasIslandModels}): the islands of the Star Atlas drawn as little floating islands of blocks instead of round planets: a grassy top
 * over a rocky cone hanging under it, and what stands on it: the Void Castle's dark keep and towers on its mountain, the Sky
 * Sanctuary's white temple with gold roof among clouds, the Fountain Island's square, fountain and trees. They turn slowly
 * in 3D with the galaxy (each block a box with lit tops and darker sides, drawn far first).
 */
public final class AtlasIslands {

    private AtlasIslands() {
    }

    public static boolean isIsland(Place place) {
        return AtlasIslandModels.isIsland(place);
    }

    private static long key(int x, int y, int z) {
        return AtlasIslandModels.key(x, y, z);
    }

    /** Projects a point of the galaxy to the screen: x, y, scale, depth; or null behind the camera. */
    public interface Projector {
        @Nullable
        float[] project(float x, float y, float z);
    }

    private static final int[][] FACES = {
            // the face's direction, then its four corners (as 0/1 offsets in x, y, z), wound the same way seen from outside
            {0, 1, 0, 0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0},
            {0, -1, 0, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1},
            {1, 0, 0, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1},
            {-1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0},
            {0, 0, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1},
            {0, 0, -1, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0},
    };
    private static final float[] SHADE = {1.0F, 0.45F, 0.78F, 0.62F, 0.7F, 0.86F};

    /**
     * Draws {@code place}'s island centred at {@code cx, cy, cz} in the galaxy, {@code size} across its radius, turned by
     * {@code spin} radians, its colours times {@code light}, into {@code buf} (POSITION_COLOR quads). Faces hidden by a
     * neighbouring block or turned away are left out; the rest are drawn far first.
     */
    public static void draw(BufferBuilder buf, Matrix4f m, Projector proj, Place place, float cx, float cy, float cz, float size,
                            float spin, float light, float alpha) {
        List<AtlasIslandModels.Block> model = AtlasIslandModels.model(place);
        Set<Long> filled = new HashSet<>();
        for (AtlasIslandModels.Block b : model) {
            filled.add(key(b.x(), b.y(), b.z()));
        }
        float cell = size / (AtlasIslandModels.R + 0.5F);
        float cs = Mth.cos(spin);
        float sn = Mth.sin(spin);
        List<float[]> quads = new ArrayList<>();
        for (AtlasIslandModels.Block b : model) {
            for (int f = 0; f < 6; f++) {
                int[] face = FACES[f];
                if (filled.contains(key(b.x() + face[0], b.y() + face[1], b.z() + face[2]))) {
                    continue;
                }
                float[] q = new float[13];
                float depth = 0.0F;
                boolean ok = true;
                for (int k = 0; k < 4; k++) {
                    float lx = (b.x() - 0.5F + face[3 + k * 3]) * cell;
                    float ly = (b.y() - 0.5F + face[4 + k * 3]) * cell;
                    float lz = (b.z() - 0.5F + face[5 + k * 3]) * cell;
                    float[] p = proj.project(cx + lx * cs - lz * sn, cy + ly, cz + lx * sn + lz * cs);
                    if (p == null) {
                        ok = false;
                        break;
                    }
                    q[k * 2] = p[0];
                    q[k * 2 + 1] = p[1];
                    depth += p[3];
                }
                if (!ok) {
                    continue;
                }
                // turned away (its corners run the other way round on the screen)
                float cross = (q[2] - q[0]) * (q[5] - q[1]) - (q[3] - q[1]) * (q[4] - q[0]);
                if (cross <= 0.0F) {
                    continue;
                }
                q[8] = depth;
                q[9] = b.color();
                q[10] = SHADE[f];
                quads.add(q);
            }
        }
        quads.sort((a, b) -> Float.compare(b[8], a[8]));
        for (float[] q : quads) {
            int c = (int) q[9];
            float s = q[10] * light;
            float r = (c >> 16 & 255) / 255.0F * s;
            float g = (c >> 8 & 255) / 255.0F * s;
            float bl = (c & 255) / 255.0F * s;
            for (int k = 0; k < 4; k++) {
                buf.addVertex(m, q[k * 2], q[k * 2 + 1], 0.0F).setColor(r, g, bl, alpha);
            }
        }
    }
}
