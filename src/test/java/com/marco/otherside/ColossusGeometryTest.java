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
    private static Set<List<Integer>> walk(ColossusShape s, int[] start) {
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
        int[][] goals = {{0, floor + 1, -52}, {14, ColossusHotel.MEZZ + 1, -30}, {24, ColossusHotel.MEZZ + 1, -40}, {-24, floor + 1, 8},
                {24, floor + 1, 8}, {-14, ColossusHotel.MEZZ + 1, -30}};
        for (int side = -1; side <= 1; side += 2) {
            Set<List<Integer>> reached = walk(body, new int[]{side * (ColossusHotel.BALCONY_U1 - 3), floor + 1, ColossusHotel.DOOR_V});
            for (int[] goal : goals) {
                assertTrue(reached.contains(List.of(goal[0], goal[1], goal[2])), "From the stage on side " + side + " to " + java.util.Arrays.toString(goal));
            }
        }
    }

    @Test
    void parkourReachesTheHotelWhileTheFootIsPlanted() {
        int base = ColossusParkour.thigh();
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
            assertTrue(legGrips >= 60, "Grips on the leg: " + legGrips);
            var trunk = ColossusParts.posed(t).get(ColossusParts.BODY);
            for (int v = ColossusHotel.DOOR_V - 1; v <= ColossusHotel.DOOR_V + 1; v++) {
                grips.add(trunk.toWorld(ColossusHotel.BALCONY_U1 + 0.5D, ColossusHotel.FLOOR + 0.5D, v + 0.5D));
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
                arrives |= seen.contains(j);
            }
            assertTrue(arrives, "From the ground to the hotel's stage at time " + t + " (reached " + seen.size() + " of " + grips.size() + ")");
        }
    }
}
