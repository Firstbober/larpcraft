package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * Large house, 9 by 7 by 12: two storeys in cobblestone and planks, a planks upper floor reached by a ladder,
 * a ridged oak-stairs roof, eight glass panes, a wooden door, a torch and a step.
 */
public final class LargeHouse extends VillagePiece {
    LargeHouse(int index, Dir facing, Box box, int depth) {
        super(index, facing, box, depth);
    }

    @Override
    public String kind() {
        return "large_house";
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 8, 0, 11, BlockKey.COBBLESTONE, 0);
        for (int y = 1; y <= 2; y++) {
            plan.fill(0, y, 0, 8, y, 0, BlockKey.COBBLESTONE, 0);
            plan.fill(0, y, 11, 8, y, 11, BlockKey.COBBLESTONE, 0);
            plan.fill(0, y, 1, 0, y, 10, BlockKey.COBBLESTONE, 0);
            plan.fill(8, y, 1, 8, y, 10, BlockKey.COBBLESTONE, 0);
            plan.clear(1, y, 1, 7, y, 10);
        }
        plan.fill(1, 3, 1, 7, 3, 10, BlockKey.PLANKS, 0);
        plan.clear(7, 3, 10, 7, 3, 10);
        for (int y = 4; y <= 5; y++) {
            plan.fill(0, y, 0, 8, y, 0, BlockKey.PLANKS, 0);
            plan.fill(0, y, 11, 8, y, 11, BlockKey.PLANKS, 0);
            plan.fill(0, y, 1, 0, y, 10, BlockKey.PLANKS, 0);
            plan.fill(8, y, 1, 8, y, 10, BlockKey.PLANKS, 0);
            plan.clear(1, y, 1, 7, y, 10);
        }
        for (int y = 1; y <= 4; y++) plan.ladder(7, y, 10, Dir.SOUTH);
        plan.door(4, 1, 0);
        plan.step(4, 1, -1, Dir.SOUTH);
        for (int[] pane : new int[][]{{2, 2, 0}, {6, 2, 0}, {2, 2, 11}, {6, 2, 11}, {2, 5, 0}, {6, 5, 0}, {2, 5, 11}, {6, 5, 11}}) {
            plan.set(pane[0], pane[1], pane[2], BlockKey.GLASS_PANE, 0);
        }
        for (int z = 0; z <= 11; z++) {
            plan.stairs(0, 6, z, BlockKey.WOODEN_STAIRS, Dir.EAST);
            plan.stairs(8, 6, z, BlockKey.WOODEN_STAIRS, Dir.WEST);
        }
        plan.fill(1, 6, 0, 7, 6, 11, BlockKey.PLANKS, 0);
        plan.torch(1, 2, 1, Dir.NORTH);
    }
}
