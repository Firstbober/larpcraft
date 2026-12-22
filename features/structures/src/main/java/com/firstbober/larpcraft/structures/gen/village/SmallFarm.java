package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

import java.util.Random;

/**
 * Small farm, 7 by 4 by 9: two strips of farmland 2 by 7 with wheat, one water channel between them, a log
 * border and dirt ground, every block at growth {@code 2 + nextInt(6)}.
 */
public final class SmallFarm extends VillagePiece {
    private final int[] growth;

    SmallFarm(int index, Dir facing, Box box, int depth, Random random) {
        super(index, facing, box, depth);
        growth = new int[2 * 7 * 2];
        for (int i = 0; i < growth.length; i++) growth[i] = 2 + random.nextInt(6);
    }

    @Override
    public String kind() {
        return "small_farm";
    }

    @Override
    public BlockKey foundation() {
        return BlockKey.DIRT;
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 6, 0, 0, BlockKey.LOG, 0);
        plan.fill(0, 0, 8, 6, 0, 8, BlockKey.LOG, 0);
        plan.fill(0, 0, 1, 0, 0, 7, BlockKey.LOG, 0);
        plan.fill(6, 0, 1, 6, 0, 7, BlockKey.LOG, 0);
        plan.fill(1, 0, 1, 5, 0, 7, BlockKey.DIRT, 0);
        plan.clear(1, 1, 1, 5, 3, 7);
        plan.fill(3, 0, 1, 3, 0, 7, BlockKey.WATER, 0);
        int cell = 0;
        for (int[] strip : new int[][]{{1, 2}, {4, 5}}) {
            for (int x : strip) {
                for (int z = 1; z <= 7; z++) {
                    plan.set(x, 0, z, BlockKey.FARMLAND, 0);
                    plan.set(x, 1, z, BlockKey.WHEAT, growth[cell++]);
                }
            }
        }
    }
}
