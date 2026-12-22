package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * Church, 5 by 12 by 9: a cobblestone tower 5 by 5 up to ten above the ground with crenellations and a
 * nine-long ladder to its platform, a cobblestone nave behind it with five cobblestone pews, fifteen glass
 * panes, four torches, a wooden door and a step.
 */
public final class Church extends VillagePiece {
    private static final int[][] PANES = {
        {0, 8, 1}, {0, 8, 3}, {4, 8, 1}, {4, 8, 3}, {1, 8, 0}, {3, 8, 0},
        {0, 4, 2}, {4, 4, 2},
        {0, 3, 6}, {0, 3, 8}, {4, 3, 6}, {4, 3, 8}, {2, 3, 8}, {0, 3, 7}, {4, 3, 7}};
    private static final int[][] PEWS = {{1, 6}, {3, 6}, {1, 7}, {3, 7}, {1, 2}};

    Church(int index, Dir facing, Box box, int depth) {
        super(index, facing, box, depth);
    }

    @Override
    public String kind() {
        return "church";
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 4, 0, 8, BlockKey.COBBLESTONE, 0);
        // Tower: hollow cobblestone up to the top, where merlons alternate with gaps.
        for (int y = 1; y <= 11; y++) {
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                    if (edge && (y < 11 || (x + z) % 2 == 0)) plan.set(x, y, z, BlockKey.COBBLESTONE, 0);
                }
            }
            if (y <= 8) plan.clear(1, y, 1, 3, y, 3);
        }
        // The platform under the crenellations, with a hole for the ladder.
        plan.fill(1, 9, 1, 3, 9, 3, BlockKey.COBBLESTONE, 0);
        plan.clear(2, 9, 3, 2, 9, 3);
        plan.clear(1, 10, 1, 3, 10, 3);
        for (int y = 1; y <= 9; y++) plan.ladder(2, y, 3, Dir.SOUTH);
        // Nave: cobblestone walls and roof, open inside, entered through the tower's back wall.
        for (int y = 1; y <= 5; y++) {
            plan.fill(0, y, 5, 0, y, 8, BlockKey.COBBLESTONE, 0);
            plan.fill(4, y, 5, 4, y, 8, BlockKey.COBBLESTONE, 0);
            plan.fill(1, y, 8, 3, y, 8, BlockKey.COBBLESTONE, 0);
            plan.clear(1, y, 5, 3, y, 7);
        }
        plan.fill(0, 6, 5, 4, 6, 8, BlockKey.COBBLESTONE, 0);
        plan.clear(2, 1, 4, 2, 2, 4);
        plan.door(2, 1, 0);
        plan.step(2, 1, -1, Dir.SOUTH);
        for (int[] pane : PANES) plan.set(pane[0], pane[1], pane[2], BlockKey.GLASS_PANE, 0);
        for (int[] pew : PEWS) plan.stairs(pew[0], 1, pew[1], BlockKey.COBBLESTONE_STAIRS, Dir.SOUTH);
        plan.torch(1, 4, 5, Dir.NORTH);
        plan.torch(3, 4, 5, Dir.NORTH);
        plan.torch(1, 4, 7, Dir.SOUTH);
        plan.torch(3, 4, 7, Dir.SOUTH);
    }
}
