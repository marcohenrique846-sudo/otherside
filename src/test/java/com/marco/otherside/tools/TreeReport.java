package com.marco.otherside.tools;

import com.marco.otherside.hearth.tree.HearthTree;
import com.marco.otherside.hearth.tree.TreeSketch;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;

/** 1.93.0: writes trees of the Hearthlands to build/trees/*.txt (x y z part), to be drawn by tools/tree_report.py. */
public final class TreeReport {
    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0], "build", "trees");
        Files.createDirectories(dir);
        for (HearthTree kind : HearthTree.values()) {
            for (int i = 0; i < 3; i++) {
                RandomSource random = RandomSource.create(kind.ordinal() * 1000L + i * 77L + 5L);
                int height = kind.least + (kind.most - kind.least) * i / 2;
                TreeSketch sketch = kind.sketch(random, height);
                var held = TreeSketch.held(sketch.cells);
                int logs = 0;
                int leaves = 0;
                int lost = 0;
                try (PrintWriter out = new PrintWriter(dir.resolve(kind.name().toLowerCase() + "_" + i + ".txt").toFile())) {
                    for (var cell : sketch.cells.long2ByteEntrySet()) {
                        long at = cell.getLongKey();
                        boolean leaf = cell.getByteValue() == TreeSketch.LEAF;
                        if (leaf && held.get(at) == 0) {
                            lost++;
                            continue;
                        }
                        logs += leaf ? 0 : 1;
                        leaves += leaf ? 1 : 0;
                        out.println(BlockPos.getX(at) + " " + BlockPos.getY(at) + " " + BlockPos.getZ(at) + " " + cell.getByteValue());
                    }
                }
                System.out.printf("%s h%d: %d logs, %d leaves, %d lost%n", kind, height, logs, leaves, lost);
            }
        }
    }
}
