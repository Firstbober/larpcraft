package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/** The well every village starts with, 6 by 6: a cobblestone shaft with water 12 deep, a gravel rim, fence posts under a cobblestone roof. */
public final class Well extends VillagePiece {
    /** Layers below ground level: the shaft floor and twelve layers of water. */
    public static final int BELOW_GROUND = 13;

    Well(int index, Dir facing, Box box, int depth) {
        super(index, facing, box, depth);
    }

    @Override
    public String kind() {
        return "well";
    }

    @Override
    public void plan(Plan plan) {
        int rim = Well.BELOW_GROUND - 1;
        plan.fill(1, 0, 1, 4, 0, 4, BlockKey.COBBLESTONE, 0);
        for (int y = 1; y <= rim; y++) {
            for (int x = 1; x <= 4; x++) {
                for (int z = 1; z <= 4; z++) {
                    boolean edge = x == 1 || x == 4 || z == 1 || z == 4;
                    plan.set(x, y, z, edge ? BlockKey.COBBLESTONE : BlockKey.WATER, 0);
                }
            }
        }
        plan.fill(0, rim, 0, 5, rim, 0, BlockKey.GRAVEL, 0);
        plan.fill(0, rim, 5, 5, rim, 5, BlockKey.GRAVEL, 0);
        plan.fill(0, rim, 1, 0, rim, 4, BlockKey.GRAVEL, 0);
        plan.fill(5, rim, 1, 5, rim, 4, BlockKey.GRAVEL, 0);
        for (int y = rim + 1; y <= rim + 3; y++) {
            plan.clear(0, y, 0, 5, y, 5);
            for (int[] corner : new int[][]{{1, 1}, {4, 1}, {1, 4}, {4, 4}}) {
                plan.set(corner[0], y, corner[1], BlockKey.FENCE, 0);
            }
        }
        plan.fill(0, rim + 4, 0, 5, rim + 4, 5, BlockKey.COBBLESTONE, 0);
    }
}
