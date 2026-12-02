package com.marco.otherside;

import com.marco.otherside.colossus.ColossusHotel;
import com.marco.otherside.colossus.ColossusParkour;
import com.marco.otherside.colossus.ColossusParts;
import com.marco.otherside.colossus.ColossusShape;
import com.marco.otherside.colossus.ColossusWalk;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 1.80.0: the colossus's hotel and the parkour on its leg, as plain geometry (the colossus's materials do not touch the game's
 * blocks until asked for one, so this runs without the game): every place of the hotel can be walked to from the landing stage
 * at the end of each tunnel, and whenever the foot is planted the grips lead from the ground up to that stage.
 */
public class ColossusGeometryTest {

    /** What one on foot can reach in the cells from {@code start} (a feet cell): a step up of one, down of a few. */
    static Set<List<Integer>> walk(ColossusShape s, int[] start) {
        Set<List<Integer>> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(List.of(start[0], start[1], start[2]));
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] d : around) {
                int u = at[0] + d[0];
                int v = at[2] + d[1];
                for (int y = at[1] + 1; y >= at[1] - 3; y--) {
                    boolean standable = s.solid(u, y - 1, v) && !s.solid(u, y, v) && !s.solid(u, y + 1, v);
                    // (a step up needs room over the one who jumps)
                    if (y > at[1] && s.solid(at[0], at[1] + 2, at[2])) {
                        continue;
                    }
                    if (standable && seen.add(List.of(u, y, v))) {
                        queue.add(new int[]{u, y, v});
                    }
                    if (standable) {
                        break;
                    }
                }
            }
        }
        return seen;
    }

    @Test
    void hotelCanBeWalked() {
        ColossusShape body = ColossusParts.shape(ColossusParts.BODY);
        int floor = ColossusHotel.FLOOR;
        int[][] goals = {{0, floor + 1, -60}, {-20, floor + 1, -90}, {24, floor + 1, -90}, {-10, floor + 1, -21}, {10, floor + 1, -9},
                {0, floor + 1, 20}, {-20, floor + 1, 12}, {0, floor + 1, 28},
                {0, ColossusHotel.LEVEL1 + 1, -60}, {20, ColossusHotel.LEVEL1 + 1, -83}, {-20, ColossusHotel.LEVEL1 + 1, 7},
                {0, ColossusHotel.LEVEL2 + 1, -60}, {-18, ColossusHotel.LEVEL2 + 1, 10}, {14, ColossusHotel.LEVEL2 + 1, -80},
                {-17, ColossusHotel.LEVEL2 + 1, -85}, {0, ColossusHotel.LEVEL3 + 1, 20}, {-17, ColossusHotel.LEVEL3 + 1, -93},
                {-20, ColossusHotel.LEVEL3 + 1, 16}, {10, ColossusHotel.LEVEL3 + 1, -93}, {22, ColossusHotel.LEVEL3 + 1, -94}};
        for (int side = -1; side <= 1; side += 2) {
            Set<List<Integer>> reached = walk(body, new int[]{side * (ColossusHotel.TERRACE_U1 - 3), floor + 1, ColossusHotel.DOOR_V});
            for (int[] goal : goals) {
                assertTrue(reached.contains(List.of(goal[0], goal[1], goal[2])), "From the terrace on side " + side + " to " + java.util.Arrays.toString(goal)
                        + " (reached " + reached.size() + ", highest " + reached.stream().mapToInt(c -> c.get(1)).max().getAsInt() + ")");
            }
        }
        // the grand stair up the lobby's well: each step is one up from the last, with room to stand and a rail on either hand
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < 9; j++) {
                for (int dv = 0; dv <= 1; dv++) {
                    int v = -82 - 2 * j - dv;
                    int u = side * 4;
                    assertTrue(body.solid(u, floor + 1 + j, v) && !body.solid(u, floor + 2 + j, v) && !body.solid(u, floor + 3 + j, v),
                            "A step to stand on at " + j + " on side " + side);
                    assertTrue(body.solid(side * 2, floor + 2 + j, v), "A rail beside step " + j);
                }
            }
        }
        // the rock is thick over the roof
        for (int u : new int[]{-32, 0, 32}) {
            for (int v : new int[]{-102, -60, 0, 42}) {
                assertTrue(com.marco.otherside.colossus.ColossusIsland.top(u, v) >= 132, "Rock over the roof at " + u + " " + v + ": " + com.marco.otherside.colossus.ColossusIsland.top(u, v));
            }
        }
    }

    @Test
    void parkourReachesTheHotelWhileTheFootIsPlanted() {
        int base = ColossusParkour.thigh();
        ColossusShape body = ColossusParts.shape(ColossusParts.BODY);
        // (the pier's end, the ledges up the wall and the terrace's end: grips of the trunk itself)
        List<int[]> fixed = new ArrayList<>();
        for (int u = 60; u <= 90; u++) {
            for (int y = ColossusHotel.PIER_Y - 2; y <= ColossusHotel.FLOOR + 1; y++) {
                for (int v = -75; v <= -55; v++) {
                    if (body.get(u, y, v) != null && body.get(u, y, v).grips()) {
                        fixed.add(new int[]{u, y, v});
                    }
                }
            }
        }
        assertTrue(fixed.size() >= 10, "Grips on the wall: " + fixed.size());
        // (mid-stance of the climbed leg, from a little after it comes down to a little before it lifts)
        for (double t : new double[]{120.0D, 180.0D, 240.0D, 300.0D, 120.0D + 5.0D * ColossusWalk.CYCLE, 300.0D + 9.0D * ColossusWalk.CYCLE}) {
            List<Vec3> grips = new ArrayList<>();
            for (int p = base; p <= base + 2; p++) {
                var posed = ColossusParts.posed(t).get(p);
                for (int[] c : ColossusParkour.grips(posed.shape(), p)) {
                    grips.add(posed.toWorld(c[0] + 0.5D, c[1] + 0.5D, c[2] + 0.5D));
                }
            }
            int legGrips = grips.size();
            assertTrue(legGrips >= 30, "Grips on the leg: " + legGrips);
            var trunk = ColossusParts.posed(t).get(ColossusParts.BODY);
            for (int[] c : fixed) {
                grips.add(trunk.toWorld(c[0] + 0.5D, c[1] + 0.5D, c[2] + 0.5D));
            }
            int low = 0;
            for (int i = 1; i < legGrips; i++) {
                if (grips.get(i).y < grips.get(low).y) {
                    low = i;
                }
            }
            assertTrue(grips.get(low).y - ColossusWalk.GROUND < 6.0D, "The first grip is low: " + (grips.get(low).y - ColossusWalk.GROUND));
            Set<Integer> seen = new HashSet<>();
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            seen.add(low);
            queue.add(low);
            while (!queue.isEmpty()) {
                int i = queue.poll();
                for (int j = 0; j < grips.size(); j++) {
                    if (!seen.contains(j) && grips.get(i).distanceTo(grips.get(j)) <= 6.0D) {
                        seen.add(j);
                        queue.add(j);
                    }
                }
            }
            boolean arrives = false;
            for (int j = legGrips; j < grips.size(); j++) {
                if (fixed.get(j - legGrips)[1] == ColossusHotel.FLOOR) {
                    arrives |= seen.contains(j);
                }
            }
            double top = -1.0E9D;
            int reachedLeg = 0;
            for (int j : seen) {
                if (j < legGrips) {
                    reachedLeg++;
                }
                top = Math.max(top, grips.get(j).y);
            }
            StringBuilder where = new StringBuilder();
            for (int j = legGrips; j < grips.size(); j++) {
                int[] c = fixed.get(j - legGrips);
                where.append(seen.contains(j) ? "+" : "-").append(c[0]).append(',').append(c[1]).append(',').append(c[2]).append(' ');
            }
            assertTrue(arrives, "From the ground to the hotel's terrace at time " + t + " " + where + " (reached " + seen.size() + " of " + grips.size() + "; leg " + reachedLeg + " of " + legGrips
                    + "; highest " + (top - ColossusWalk.GROUND) + ")");
        }
    }
}
