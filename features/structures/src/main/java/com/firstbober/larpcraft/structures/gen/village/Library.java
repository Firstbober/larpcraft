package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * Library, 9 by 9 by 6: cobblestone lower and planks upper walls, a stepped cobblestone roof with oak-stairs
 * eaves, eighteen glass panes, a seven-long bookshelf row with an oak-stairs reading desk, two tables, a
 * crafting table, a wooden door and a step.
 */
public final class Library extends VillagePiece {
    private static final int[][] PANES = {
        {2, 2, 0}, {6, 2, 0}, {2, 4, 0}, {4, 4, 0}, {6, 4, 0},
        {2, 2, 5}, {6, 2, 5}, {2, 4, 5}, {4, 4, 5}, {6, 4, 5},
        {0, 2, 2}, {0, 2, 4}, {0, 4, 1}, {0, 4, 3},
        {8, 2, 2}, {8, 2, 4}, {8, 4, 1}, {8, 4, 3}};

    Library(int index, Dir facing, Box box, int depth) {
        super(index, facing, box, depth);
    }

    @Override
    public String kind() {
        return "library";
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 8, 0, 5, BlockKey.COBBLESTONE, 0);
        for (int y = 1; y <= 5; y++) {
            BlockKey wall = y <= 3 ? BlockKey.COBBLESTONE : BlockKey.PLANKS;
            plan.fill(0, y, 0, 8, y, 0, wall, 0);
            plan.fill(0, y, 5, 8, y, 5, wall, 0);
            plan.fill(0, y, 1, 0, y, 4, wall, 0);
            plan.fill(8, y, 1, 8, y, 4, wall, 0);
            plan.clear(1, y, 1, 7, y, 4);
        }
        plan.door(4, 1, 0);
        plan.step(4, 1, -1, Dir.SOUTH);
        for (int[] pane : PANES) plan.set(pane[0], pane[1], pane[2], BlockKey.GLASS_PANE, 0);
        // Roof: three cobblestone steps rising to the ridge, oak stairs along the eaves.
        plan.fill(0, 6, 0, 8, 6, 5, BlockKey.COBBLESTONE, 0);
        for (int z = 0; z <= 5; z++) {
            plan.stairs(0, 6, z, BlockKey.WOODEN_STAIRS, Dir.EAST);
            plan.stairs(8, 6, z, BlockKey.WOODEN_STAIRS, Dir.WEST);
        }
        plan.fill(1, 7, 0, 7, 7, 5, BlockKey.COBBLESTONE, 0);
        plan.fill(3, 8, 0, 5, 8, 5, BlockKey.COBBLESTONE, 0);
        plan.fill(1, 1, 4, 7, 1, 4, BlockKey.BOOKSHELF, 0);
        plan.stairs(4, 1, 3, BlockKey.WOODEN_STAIRS, Dir.SOUTH);
        plan.set(1, 1, 2, BlockKey.FENCE, 0);
        plan.set(1, 2, 2, BlockKey.WOODEN_PRESSURE_PLATE, 0);
        plan.set(7, 1, 2, BlockKey.FENCE, 0);
        plan.set(7, 2, 2, BlockKey.WOODEN_PRESSURE_PLATE, 0);
        plan.set(1, 1, 3, BlockKey.CRAFTING_TABLE, 0);
    }
}
