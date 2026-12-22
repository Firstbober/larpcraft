package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * Small house, 4 by 6 or 7 by 5: cobblestone floor with a 2 by 3 dirt patch, log posts, planks walls, a log
 * parapet one above the walls with the log roof plate at that level or one higher, two glass panes, a table
 * two times in three, a wooden door and a cobblestone step.
 */
public final class SmallHouse extends VillagePiece {
    private final boolean table;

    SmallHouse(int index, Dir facing, Box box, int depth, boolean table) {
        super(index, facing, box, depth);
        this.table = table;
    }

    public boolean hasTable() {
        return table;
    }

    @Override
    public String kind() {
        return "small_house";
    }

    @Override
    public void plan(Plan plan) {
        int plate = plan.height() - 1;
        plan.fill(0, 0, 0, 3, 0, 4, BlockKey.COBBLESTONE, 0);
        plan.fill(1, 0, 2, 2, 0, 4, BlockKey.DIRT, 0);
        for (int y = 1; y < plate; y++) {
            for (int x = 0; x <= 3; x++) {
                for (int z = 0; z <= 4; z++) {
                    boolean edge = x == 0 || x == 3 || z == 0 || z == 4;
                    boolean post = (x == 0 || x == 3) && (z == 0 || z == 4);
                    if (edge && !(y == 5)) plan.set(x, y, z, post ? BlockKey.LOG : BlockKey.PLANKS, 0);
                }
            }
            plan.clear(1, y, 1, 2, y, 3);
        }
        if (plate == 6) {
            // The parapet: a log ring one above the walls, open inside.
            plan.fill(0, 5, 0, 3, 5, 0, BlockKey.LOG, 0);
            plan.fill(0, 5, 4, 3, 5, 4, BlockKey.LOG, 0);
            plan.fill(0, 5, 1, 0, 5, 3, BlockKey.LOG, 0);
            plan.fill(3, 5, 1, 3, 5, 3, BlockKey.LOG, 0);
        }
        plan.fill(0, plate, 0, 3, plate, 4, BlockKey.LOG, 0);
        plan.door(1, 1, 0);
        plan.set(2, 2, 0, BlockKey.GLASS_PANE, 0);
        plan.set(2, 2, 4, BlockKey.GLASS_PANE, 0);
        if (table) {
            plan.set(2, 1, 1, BlockKey.FENCE, 0);
            plan.set(2, 2, 1, BlockKey.WOODEN_PRESSURE_PLATE, 0);
        }
        plan.step(1, 1, -1, Dir.SOUTH);
    }
}
