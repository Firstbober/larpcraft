package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * Butcher's shop, 9 by 7 by 11: a house 9 by 6 by 6 in cobblestone and planks with an oak-stairs roof, eight
 * glass panes, a double-stone-slab counter, a table, two wooden doors and two torches; behind it a fenced
 * dirt yard 7 by 5.
 */
public final class Butcher extends VillagePiece {
    private static final int[][] PANES = {{1, 2, 0}, {3, 2, 0}, {5, 2, 0}, {7, 2, 0}, {2, 2, 5}, {6, 2, 5}, {0, 2, 2}, {8, 2, 2}};

    Butcher(int index, Dir facing, Box box, int depth) {
        super(index, facing, box, depth);
    }

    @Override
    public String kind() {
        return "butcher";
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 8, 0, 5, BlockKey.COBBLESTONE, 0);
        for (int y = 1; y <= 3; y++) {
            BlockKey wall = y == 1 ? BlockKey.COBBLESTONE : BlockKey.PLANKS;
            plan.fill(0, y, 0, 8, y, 0, wall, 0);
            plan.fill(0, y, 5, 8, y, 5, wall, 0);
            plan.fill(0, y, 1, 0, y, 4, wall, 0);
            plan.fill(8, y, 1, 8, y, 4, wall, 0);
            plan.clear(1, y, 1, 7, y, 4);
        }
        plan.door(2, 1, 0);
        plan.door(6, 1, 0);
        plan.step(2, 1, -1, Dir.SOUTH);
        plan.step(6, 1, -1, Dir.SOUTH);
        for (int[] pane : PANES) plan.set(pane[0], pane[1], pane[2], BlockKey.GLASS_PANE, 0);
        for (int z = 0; z <= 5; z++) {
            plan.stairs(0, 4, z, BlockKey.WOODEN_STAIRS, Dir.EAST);
            plan.stairs(8, 4, z, BlockKey.WOODEN_STAIRS, Dir.WEST);
            plan.stairs(1, 5, z, BlockKey.WOODEN_STAIRS, Dir.EAST);
            plan.stairs(7, 5, z, BlockKey.WOODEN_STAIRS, Dir.WEST);
        }
        plan.fill(1, 4, 0, 7, 4, 5, BlockKey.PLANKS, 0);
        plan.fill(2, 5, 0, 6, 5, 5, BlockKey.PLANKS, 0);
        plan.fill(1, 1, 3, 3, 1, 3, BlockKey.DOUBLE_SLAB, 0);
        plan.set(7, 1, 3, BlockKey.FENCE, 0);
        plan.set(7, 2, 3, BlockKey.WOODEN_PRESSURE_PLATE, 0);
        plan.torch(1, 3, 4, Dir.WEST);
        plan.torch(7, 3, 4, Dir.EAST);
        // Yard: dirt under open sky, a fence along its back and sides, the house closing the front.
        plan.fill(1, 0, 6, 7, 0, 10, BlockKey.DIRT, 0);
        plan.clear(0, 1, 6, 8, 3, 10);
        plan.fill(0, 1, 6, 0, 1, 10, BlockKey.FENCE, 0);
        plan.fill(8, 1, 6, 8, 1, 10, BlockKey.FENCE, 0);
        plan.fill(1, 1, 10, 7, 1, 10, BlockKey.FENCE, 0);
    }
}
