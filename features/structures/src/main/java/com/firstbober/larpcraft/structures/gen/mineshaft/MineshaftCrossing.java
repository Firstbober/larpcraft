package com.firstbober.larpcraft.structures.gen.mineshaft;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.WorldAccess;

import java.util.Random;

/**
 * A crossing: 5 by 5, three high or (1 in 4) seven high, fully carved, a planks pillar at each inner corner under
 * a ceiling and a planks floor where the ground has no solid top. Three exits at floor level on the sides the
 * branch does not enter from, plus four one floor up, half of them, on a two-floored crossing.
 *
 * <p>A crossing has no facing: its local coordinates are world coordinates.
 */
public final class MineshaftCrossing extends MineshaftPiece {
    /** The side the branch enters from. */
    private final Dir entrance;
    public final boolean twoFloors;

    MineshaftCrossing(int depth, Box box, Dir entrance) {
        super(box, null, depth);
        this.entrance = entrance;
        twoFloors = box.ySpan() > 3;
    }

    static Box findCrossing(Mineshaft builder, Random random, int footX, int footY, int footZ, Dir facing) {
        int y1 = random.nextInt(4) == 0 ? 6 : 2;
        Box box = switch (facing) {
            default -> new Box(-1, 0, -4, 3, y1, 0);
            case SOUTH -> new Box(-1, 0, 0, 3, y1, 4);
            case WEST -> new Box(-4, 0, -1, 0, y1, 3);
            case EAST -> new Box(0, 0, -1, 4, y1, 3);
        };
        box.move(footX, footY, footZ);
        return builder.collides(box) ? null : box;
    }

    @Override
    public String kind() {
        return "crossing";
    }

    @Override
    public void addChildren(MineshaftPiece start, Mineshaft builder, Random random) {
        int depth = this.depth;
        Box b = box;
        switch (entrance) {
            case NORTH -> {
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, b.minY, b.minZ - 1, Dir.NORTH, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY, b.minZ + 1, Dir.WEST, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY, b.minZ + 1, Dir.EAST, depth);
            }
            case SOUTH -> {
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, b.minY, b.maxZ + 1, Dir.SOUTH, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY, b.minZ + 1, Dir.WEST, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY, b.minZ + 1, Dir.EAST, depth);
            }
            case WEST -> {
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, b.minY, b.minZ - 1, Dir.NORTH, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, b.minY, b.maxZ + 1, Dir.SOUTH, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY, b.minZ + 1, Dir.WEST, depth);
            }
            default -> {
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, b.minY, b.minZ - 1, Dir.NORTH, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, b.minY, b.maxZ + 1, Dir.SOUTH, depth);
                Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY, b.minZ + 1, Dir.EAST, depth);
            }
        }
        if (twoFloors) {
            int upper = b.minY + 4;
            if (random.nextBoolean()) Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, upper, b.minZ - 1, Dir.NORTH, depth);
            if (random.nextBoolean()) Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, upper, b.minZ + 1, Dir.WEST, depth);
            if (random.nextBoolean()) Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, upper, b.minZ + 1, Dir.EAST, depth);
            if (random.nextBoolean()) Mineshaft.generateAndAddPiece(start, builder, random, b.minX + 1, upper, b.maxZ + 1, Dir.SOUTH, depth);
        }
    }

    @Override
    public void postProcess(WorldAccess world) {
        if (isInInvalidLocation(world)) return;
        int x0 = box.minX, x1 = box.maxX, y0 = box.minY, y1 = box.maxY, z0 = box.minZ, z1 = box.maxZ;
        if (twoFloors) {
            generateBox(world, x0 + 1, y0, z0, x1 - 1, y0 + 2, z1, BlockKey.AIR, BlockKey.AIR, false);
            generateBox(world, x0, y0, z0 + 1, x1, y0 + 2, z1 - 1, BlockKey.AIR, BlockKey.AIR, false);
            generateBox(world, x0 + 1, y1 - 2, z0, x1 - 1, y1, z1, BlockKey.AIR, BlockKey.AIR, false);
            generateBox(world, x0, y1 - 2, z0 + 1, x1, y1, z1 - 1, BlockKey.AIR, BlockKey.AIR, false);
            generateBox(world, x0 + 1, y0 + 3, z0 + 1, x1 - 1, y0 + 3, z1 - 1, BlockKey.AIR, BlockKey.AIR, false);
        } else {
            generateBox(world, x0 + 1, y0, z0, x1 - 1, y1, z1, BlockKey.AIR, BlockKey.AIR, false);
            generateBox(world, x0, y0, z0 + 1, x1, y1, z1 - 1, BlockKey.AIR, BlockKey.AIR, false);
        }
        placeSupportPillar(world, x0 + 1, y0, z0 + 1, y1);
        placeSupportPillar(world, x0 + 1, y0, z1 - 1, y1);
        placeSupportPillar(world, x1 - 1, y0, z0 + 1, y1);
        placeSupportPillar(world, x1 - 1, y0, z1 - 1, y1);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                setPlanksBlock(world, x, y0 - 1, z);
            }
        }
    }

    private void placeSupportPillar(WorldAccess world, int x, int y0, int z, int y1) {
        if (block(world, x, y1 + 1, z) != 0) generateBox(world, x, y0, z, x, y1, z, BlockKey.PLANKS, BlockKey.PLANKS, false);
    }
}
