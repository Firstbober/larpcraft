package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.LootStack;
import com.firstbober.larpcraft.structures.gen.LootTables;

import java.util.Random;

/**
 * Blacksmith, 10 by 6 by 7: cobblestone floor and stone-slab roof, planks walls with log posts, four glass
 * panes, a cobblestone forge with two lava at local {@code z=5} behind iron bars at local {@code z=4}, two
 * furnaces, a double-stone-slab table, a table, a chest with {@code 3 + nextInt(6)} stacks of the weaponsmith's
 * loot, two wooden doors and steps.
 */
public final class Blacksmith extends VillagePiece {
    private final LootStack[] loot;

    Blacksmith(int index, Dir facing, Box box, int depth, Random random) {
        super(index, facing, box, depth);
        loot = LootTables.blacksmith(random);
    }

    @Override
    public String kind() {
        return "blacksmith";
    }

    @Override
    public LootStack[] loot() {
        return loot;
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 9, 0, 6, BlockKey.COBBLESTONE, 0);
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x <= 9; x++) {
                for (int z = 0; z <= 6; z++) {
                    boolean edge = x == 0 || x == 9 || z == 0 || z == 6;
                    boolean post = (x == 0 || x == 9) && (z == 0 || z == 6);
                    if (edge) plan.set(x, y, z, post ? BlockKey.LOG : BlockKey.PLANKS, 0);
                }
            }
            plan.clear(1, y, 1, 8, y, 5);
        }
        plan.fill(0, 5, 0, 9, 5, 6, BlockKey.SLAB, 0);
        plan.door(4, 1, 0);
        plan.door(5, 1, 0);
        plan.step(4, 1, -1, Dir.SOUTH);
        plan.step(5, 1, -1, Dir.SOUTH);
        for (int[] pane : new int[][]{{2, 3, 0}, {7, 3, 0}, {0, 3, 3}, {9, 3, 3}}) {
            plan.set(pane[0], pane[1], pane[2], BlockKey.GLASS_PANE, 0);
        }
        // Forge: two lava under a cobblestone hood, iron bars in front of them.
        plan.set(3, 1, 5, BlockKey.LAVA, 0);
        plan.set(4, 1, 5, BlockKey.LAVA, 0);
        plan.set(3, 2, 5, BlockKey.COBBLESTONE, 0);
        plan.set(4, 2, 5, BlockKey.COBBLESTONE, 0);
        plan.set(3, 1, 4, BlockKey.IRON_BARS, 0);
        plan.set(4, 1, 4, BlockKey.IRON_BARS, 0);
        plan.furnace(2, 1, 6, Dir.NORTH);
        plan.furnace(5, 1, 6, Dir.NORTH);
        plan.fill(1, 1, 4, 2, 1, 4, BlockKey.DOUBLE_SLAB, 0);
        plan.set(7, 1, 2, BlockKey.FENCE, 0);
        plan.set(7, 2, 2, BlockKey.WOODEN_PRESSURE_PLATE, 0);
        plan.set(8, 1, 6, BlockKey.CHEST, 0);
    }
}
