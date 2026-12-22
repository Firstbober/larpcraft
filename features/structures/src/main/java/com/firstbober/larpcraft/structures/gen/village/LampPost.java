package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

/**
 * A lamp post, 3 by 4 by 2: three oak fences, white wool and a torch on each of its four sides. The front
 * torch hangs over the street it stands beside.
 */
public final class LampPost extends VillagePiece {
    static final int WIDTH = 3;
    static final int DEPTH = 2;

    LampPost(int index, Dir facing, Box box, int depth) {
        super(index, facing, box, depth);
    }

    @Override
    public String kind() {
        return "lamp";
    }

    @Override
    public void plan(Plan plan) {
        for (int y = 0; y <= 2; y++) plan.set(1, y, 0, BlockKey.FENCE, 0);
        plan.set(1, 3, 0, BlockKey.WOOL, 0);
        plan.torch(0, 3, 0, Dir.EAST);
        plan.torch(2, 3, 0, Dir.WEST);
        plan.torch(1, 3, 1, Dir.NORTH);
        plan.torch(1, 3, -1, Dir.SOUTH);
    }
}
