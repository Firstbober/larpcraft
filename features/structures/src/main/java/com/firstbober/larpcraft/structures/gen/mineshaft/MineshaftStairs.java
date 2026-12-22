package com.firstbober.larpcraft.structures.gen.mineshaft;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.WorldAccess;

import java.util.Random;

/**
 * A staircase: 3 by 8 by 9, descending five blocks over eight, with a 3 by 2 opening at the top, a 3 by 3 landing
 * at the bottom and five steps; the branch continues from the low end.
 */
public final class MineshaftStairs extends MineshaftPiece {
    MineshaftStairs(int depth, Box box, Dir facing) {
        super(box, facing, depth);
    }

    static Box findStairs(Mineshaft builder, int footX, int footY, int footZ, Dir facing) {
        Box box = switch (facing) {
            default -> new Box(0, -5, -8, 2, 2, 0);
            case SOUTH -> new Box(0, -5, 0, 2, 2, 8);
            case WEST -> new Box(-8, -5, 0, 0, 2, 2);
            case EAST -> new Box(0, -5, 0, 8, 2, 2);
        };
        box.move(footX, footY, footZ);
        return builder.collides(box) ? null : box;
    }

    @Override
    public String kind() {
        return "stairs";
    }

    @Override
    public void addChildren(MineshaftPiece start, Mineshaft builder, Random random) {
        Box b = box;
        switch (facing) {
            case NORTH -> Mineshaft.generateAndAddPiece(start, builder, random, b.minX, b.minY, b.minZ - 1, Dir.NORTH, depth);
            case SOUTH -> Mineshaft.generateAndAddPiece(start, builder, random, b.minX, b.minY, b.maxZ + 1, Dir.SOUTH, depth);
            case WEST -> Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY, b.minZ, Dir.WEST, depth);
            default -> Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY, b.minZ, Dir.EAST, depth);
        }
    }

    @Override
    public void postProcess(WorldAccess world) {
        if (isInInvalidLocation(world)) return;
        generateBox(world, 0, 5, 0, 2, 7, 1, BlockKey.AIR, BlockKey.AIR, false);
        generateBox(world, 0, 0, 7, 2, 2, 8, BlockKey.AIR, BlockKey.AIR, false);
        for (int i = 0; i < 5; i++) {
            generateBox(world, 0, 5 - i - (i < 4 ? 1 : 0), 2 + i, 2, 7 - i, 2 + i, BlockKey.AIR, BlockKey.AIR, false);
        }
    }
}
