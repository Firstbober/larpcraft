package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * Hut with garden, 5 by 6 by 5: cobblestone floor and corner posts, planks walls, a log ring with a planks
 * roof, three glass panes, an open doorway and a torch. Half of them have a fence railing on the roof and a
 * four-long ladder to it.
 */
public final class Hut extends VillagePiece {
    private final boolean roofAccess;

    Hut(int index, Dir facing, Box box, int depth, boolean roofAccess) {
        super(index, facing, box, depth);
        this.roofAccess = roofAccess;
    }

    public boolean hasRoofAccess() {
        return roofAccess;
    }

    @Override
    public String kind() {
        return "hut";
    }

    @Override
    public void plan(Plan plan) {
        plan.fill(0, 0, 0, 4, 0, 4, BlockKey.COBBLESTONE, 0);
        for (int y = 1; y <= 3; y++) {
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                    boolean post = (x == 0 || x == 4) && (z == 0 || z == 4);
                    if (edge) plan.set(x, y, z, post ? BlockKey.COBBLESTONE : BlockKey.PLANKS, 0);
                }
            }
            plan.clear(1, y, 1, 3, y, 3);
        }
        plan.clear(2, 1, 0, 2, 2, 0);
        plan.set(1, 2, 0, BlockKey.GLASS_PANE, 0);
        plan.set(3, 2, 0, BlockKey.GLASS_PANE, 0);
        plan.set(2, 2, 4, BlockKey.GLASS_PANE, 0);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                plan.set(x, 4, z, edge ? BlockKey.LOG : BlockKey.PLANKS, 0);
            }
        }
        if (roofAccess) {
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                    if (edge && !(x == 1 && z == 4)) plan.set(x, 5, z, BlockKey.FENCE, 0);
                }
            }
            for (int y = 1; y <= 4; y++) plan.ladder(1, y, 5, Dir.NORTH);
        }
        plan.torch(2, 3, 1, Dir.NORTH);
        plan.step(2, 1, -1, Dir.SOUTH);
    }
}
