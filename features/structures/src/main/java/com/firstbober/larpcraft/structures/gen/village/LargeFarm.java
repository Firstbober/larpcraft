package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

import java.util.Random;

/**
 * Large farm, 13 by 4 by 9: four strips of farmland 2 by 7 with wheat, two water channels between them, a
 * dirt path down the middle, a log border and dirt ground, every block at growth {@code 2 + nextInt(6)}.
 */
public final class LargeFarm extends VillagePiece {
    static final int[][] STRIPS = {{1, 2}, {4, 5}, {7, 8}, {10, 11}};

    private final int[] growth;

    LargeFarm(int index, Dir facing, Box box, int depth, Random random) {
        super(index, facing, box, depth);
        growth = new int[STRIPS.length * 7 * 2];
        for (int i = 0; i < growth.length; i++) growth[i] = 2 + random.nextInt(6);
    }

    @Override
    public String kind() {
        return "large_farm";
    }

    @Override
    public BlockKey foundation() {
        return BlockKey.DIRT;
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 12, 0, 0, BlockKey.LOG, 0);
        plan.fill(0, 0, 8, 12, 0, 8, BlockKey.LOG, 0);
        plan.fill(0, 0, 1, 0, 0, 7, BlockKey.LOG, 0);
        plan.fill(12, 0, 1, 12, 0, 7, BlockKey.LOG, 0);
        plan.fill(1, 0, 1, 11, 0, 7, BlockKey.DIRT, 0);
        plan.clear(1, 1, 1, 11, 3, 7);
        for (int x : new int[]{3, 9}) plan.fill(x, 0, 1, x, 0, 7, BlockKey.WATER, 0);
        int cell = 0;
        for (int[] strip : STRIPS) {
            for (int x : strip) {
                for (int z = 1; z <= 7; z++) {
                    plan.set(x, 0, z, BlockKey.FARMLAND, 0);
                    plan.set(x, 1, z, BlockKey.WHEAT, growth[cell++]);
                }
            }
        }
    }
}
