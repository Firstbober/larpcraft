package com.firstbober.larpcraft.structures.gen.mineshaft;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.Metas;
import com.firstbober.larpcraft.structures.gen.WorldAccess;

import java.util.Random;

/**
 * A corridor: 3 wide, 3 tall, {@code nextInt(3) + 2} sections of five blocks. Rails on a third of them, a spider
 * corridor (cobwebs, a spawner) on 1 in 23 of the rest. The lower two layers are always carved and the ceiling at
 * 80 %; every section boundary gets a fence support under a planks beam when the ceiling above both walls is
 * not air, with wall torches on the beam's faces at 5 % unless the beam is only the two post tops (1 in 4);
 * the first and last beams stand on log pillars or hang from fences. Chest minecarts at 1 % per section cell.
 */
public final class MineshaftCorridor extends MineshaftPiece {
    /** Where {@code larpcraft-mobs} registers the cave spider. */
    public static final String CAVE_SPIDER = "larpcraft-mobs:cave_spider";

    public final boolean hasRails;
    public final boolean spiderCorridor;
    public final int numSections;
    /** Per section, the {@code nextInt(3)} of the spawner's cell, drawn once per piece rather than per chunk. */
    private final int[] spiderOffsets;
    /** Base for all of this piece's post-process streams; stored at assembly, never drawn per requested chunk. */
    private final long writeSeed;

    MineshaftCorridor(int depth, Random random, Box box, Dir facing, Random pieceRandom) {
        super(box, facing, depth);
        hasRails = random.nextInt(3) == 0;
        spiderCorridor = !hasRails && random.nextInt(23) == 0;
        numSections = facing.isZAxis() ? box.zSpan() / 5 : box.xSpan() / 5;
        spiderOffsets = new int[numSections];
        for (int section = 0; section < numSections; section++) spiderOffsets[section] = pieceRandom.nextInt(3);
        writeSeed = pieceRandom.nextLong();
    }

    /** Tries the drawn length, then shorter by one section each time, until a box fits; {@code null} when none does. */
    static Box findCorridorSize(Mineshaft builder, Random random, int footX, int footY, int footZ, Dir facing) {
        for (int length = random.nextInt(3) + 2; length > 0; length--) {
            int blockLength = length * 5;
            Box box = switch (facing) {
                default -> new Box(0, 0, -(blockLength - 1), 2, 2, 0);
                case SOUTH -> new Box(0, 0, 0, 2, 2, blockLength - 1);
                case WEST -> new Box(-(blockLength - 1), 0, 0, 0, 2, 2);
                case EAST -> new Box(0, 0, 0, blockLength - 1, 2, 2);
            };
            box.move(footX, footY, footZ);
            if (!builder.collides(box)) return box;
        }
        return null;
    }

    @Override
    public String kind() {
        return "corridor";
    }

    @Override
    public void addChildren(MineshaftPiece start, Mineshaft builder, Random random) {
        int depth = this.depth;
        Dir facing = this.facing;
        Box b = box;
        int endSelection = random.nextInt(4);
        switch (facing) {
            case NORTH -> {
                if (endSelection <= 1) Mineshaft.generateAndAddPiece(start, builder, random, b.minX, b.minY - 1 + random.nextInt(3), b.minZ - 1, facing, depth);
                else if (endSelection == 2) Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY - 1 + random.nextInt(3), b.minZ, Dir.WEST, depth);
                else Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY - 1 + random.nextInt(3), b.minZ, Dir.EAST, depth);
            }
            case SOUTH -> {
                if (endSelection <= 1) Mineshaft.generateAndAddPiece(start, builder, random, b.minX, b.minY - 1 + random.nextInt(3), b.maxZ + 1, facing, depth);
                else if (endSelection == 2) Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY - 1 + random.nextInt(3), b.maxZ - 3, Dir.WEST, depth);
                else Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY - 1 + random.nextInt(3), b.maxZ - 3, Dir.EAST, depth);
            }
            case WEST -> {
                if (endSelection <= 1) Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY - 1 + random.nextInt(3), b.minZ, facing, depth);
                else if (endSelection == 2) Mineshaft.generateAndAddPiece(start, builder, random, b.minX, b.minY - 1 + random.nextInt(3), b.minZ - 1, Dir.NORTH, depth);
                else Mineshaft.generateAndAddPiece(start, builder, random, b.minX, b.minY - 1 + random.nextInt(3), b.maxZ + 1, Dir.SOUTH, depth);
            }
            default -> {
                if (endSelection <= 1) Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY - 1 + random.nextInt(3), b.minZ, facing, depth);
                else if (endSelection == 2) Mineshaft.generateAndAddPiece(start, builder, random, b.maxX - 3, b.minY - 1 + random.nextInt(3), b.minZ - 1, Dir.NORTH, depth);
                else Mineshaft.generateAndAddPiece(start, builder, random, b.maxX - 3, b.minY - 1 + random.nextInt(3), b.maxZ + 1, Dir.SOUTH, depth);
            }
        }
        if (depth < Mineshaft.MAX_DEPTH) {
            if (facing != Dir.NORTH && facing != Dir.SOUTH) {
                for (int x = b.minX + 3; x + 3 <= b.maxX; x += 5) {
                    int selection = random.nextInt(5);
                    if (selection == 0) Mineshaft.generateAndAddPiece(start, builder, random, x, b.minY, b.minZ - 1, Dir.NORTH, depth + 1);
                    else if (selection == 1) Mineshaft.generateAndAddPiece(start, builder, random, x, b.minY, b.maxZ + 1, Dir.SOUTH, depth + 1);
                }
            } else {
                for (int z = b.minZ + 3; z + 3 <= b.maxZ; z += 5) {
                    int selection = random.nextInt(5);
                    if (selection == 0) Mineshaft.generateAndAddPiece(start, builder, random, b.minX - 1, b.minY, z, Dir.WEST, depth + 1);
                    else if (selection == 1) Mineshaft.generateAndAddPiece(start, builder, random, b.maxX + 1, b.minY, z, Dir.EAST, depth + 1);
                }
            }
        }
    }

    @Override
    public void postProcess(WorldAccess world) {
        if (isInInvalidLocation(world)) return;
        long pieceSeed = writeSeed;
        int length = numSections * 5 - 1;
        generateBox(world, 0, 0, 0, 2, 1, length, BlockKey.AIR, BlockKey.AIR, false);
        generateMaybeBox(world, stream(pieceSeed, 1, 0), 0.8F, 0, 2, 0, 2, 2, length, BlockKey.AIR, BlockKey.AIR, false, false);
        if (spiderCorridor) {
            generateMaybeBox(world, stream(pieceSeed, 2, 0), 0.6F, 0, 0, 0, 2, 1, length, BlockKey.COBWEB, BlockKey.AIR, false, true);
        }

        for (int section = 0; section < numSections; section++) {
            int z = 2 + section * 5;
            placeSupport(world, stream(pieceSeed, 3, section), 0, 0, z, 2, 2);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8), 0.1F, 0, 2, z - 1);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 1), 0.1F, 2, 2, z - 1);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 2), 0.1F, 0, 2, z + 1);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 3), 0.1F, 2, 2, z + 1);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 4), 0.05F, 0, 2, z - 2);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 5), 0.05F, 2, 2, z - 2);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 6), 0.05F, 0, 2, z + 2);
            maybePlaceCobWeb(world, stream(pieceSeed, 4, section * 8 + 7), 0.05F, 2, 2, z + 2);
            Random leftChest = stream(pieceSeed, 5, section * 2);
            if (leftChest.nextInt(100) == 0) createChest(world, leftChest, 2, 0, z - 1);
            Random rightChest = stream(pieceSeed, 5, section * 2 + 1);
            if (rightChest.nextInt(100) == 0) createChest(world, rightChest, 0, 0, z + 1);
        }
        placeSpiderSpawner(world);

        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= length; z++) {
                setPlanksBlock(world, x, -1, z);
            }
        }

        placeDoubleLowerOrUpperSupport(world, 0, -1, 2);
        if (numSections > 1) placeDoubleLowerOrUpperSupport(world, 0, -1, length - 2);

        if (hasRails) {
            for (int z = 0; z <= length; z++) {
                int floor = block(world, 1, -1, z);
                if (floor != 0 && world.sturdy(wx(1, z), wy(-1), wz(1, z))) {
                    maybeGenerateBlock(world, stream(pieceSeed, 6, z),
                        isInterior(world, 1, 0, z) ? 0.7F : 0.9F, 1, 0, z, BlockKey.RAIL, 0);
                }
            }
        }
    }

    private static Random stream(long seed, int purpose, int index) {
        return new Random(seed ^ (long) purpose << 32 ^ Integer.toUnsignedLong(index));
    }

    private void placeSupport(WorldAccess world, Random random, int x0, int y0, int z, int y1, int x1) {
        if (isSupportingBox(world, x0, x1, y1, z)) {
            generateBox(world, x0, y0, z, x0, y1 - 1, z, BlockKey.FENCE, BlockKey.FENCE, false);
            generateBox(world, x1, y0, z, x1, y1 - 1, z, BlockKey.FENCE, BlockKey.FENCE, false);
            if (random.nextInt(4) == 0) {
                generateBox(world, x0, y1, z, x0, y1, z, BlockKey.PLANKS, BlockKey.PLANKS, false);
                generateBox(world, x1, y1, z, x1, y1, z, BlockKey.PLANKS, BlockKey.PLANKS, false);
            } else {
                generateBox(world, x0, y1, z, x1, y1, z, BlockKey.PLANKS, BlockKey.PLANKS, false);
                placeWallTorch(world, random, x0 + 1, y1, z - 1, localZ());
                placeWallTorch(world, random, x0 + 1, y1, z + 1, localZ().opposite());
            }
        }
    }

    /**
     * A torch on the given face of the beam's middle block at 5 %. Beta has no wall torch: a torch on a wall is
     * {@code Block.TORCH} with wall metadata, and Beta torches drop without their wall, so it is skipped when the
     * beam cell lies in another chunk or the wall is not solid.
     */
    private void placeWallTorch(WorldAccess world, Random random, int x, int y, int z, Dir wall) {
        if (!(random.nextFloat() < 0.05F)) return;
        int X = wx(x, z), Y = wy(y), Z = wz(x, z);
        int wallX = X + wall.stepX, wallZ = Z + wall.stepZ;
        if (world.inChunk(X, Y, Z) && world.inChunk(wallX, Y, wallZ) && world.sturdy(wallX, Y, wallZ)) {
            place(world, BlockKey.TORCH, Metas.torch(wall), x, y, z);
        }
    }

    private void maybePlaceCobWeb(WorldAccess world, Random random, float probability, int x, int y, int z) {
        if (isInterior(world, x, y, z) && random.nextFloat() < probability && hasSturdyNeighbours(world, x, y, z, 2)) {
            place(world, BlockKey.COBWEB, 0, x, y, z);
        }
    }

    private boolean hasSturdyNeighbours(WorldAccess world, int x, int y, int z, int count) {
        int X = wx(x, z), Y = wy(y), Z = wz(x, z);
        int sturdy = 0;
        for (Dir dir : Dir.values()) {
            int nX = X + dir.stepX, nZ = Z + dir.stepZ;
            if (world.inChunk(nX, Y, nZ) && world.sturdy(nX, Y, nZ) && ++sturdy >= count) return true;
        }
        if (world.inChunk(X, Y - 1, Z) && world.sturdy(X, Y - 1, Z) && ++sturdy >= count) return true;
        return world.inChunk(X, Y + 1, Z) && world.sturdy(X, Y + 1, Z) && ++sturdy >= count;
    }

    private void createChest(WorldAccess world, Random random, int x, int y, int z) {
        int X = wx(x, z), Y = wy(y), Z = wz(x, z);
        if (world.inChunk(X, Y, Z) && world.block(X, Y, Z) == 0 && world.block(X, Y - 1, Z) != 0) {
            place(world, BlockKey.RAIL, random.nextBoolean() ? 0 : 1, x, y, z);
            world.chestMinecart(X, Y, Z, random.nextLong());
        }
    }

    /**
     * Once per spider corridor, at {@code (1, 0, section start - 1 + nextInt(3))} of the first section whose cell
     * is underground. The section is chosen from the preview alone, so every chunk agrees which one it is.
     */
    private void placeSpiderSpawner(WorldAccess world) {
        if (!spiderCorridor) return;
        for (int section = 0; section < numSections; section++) {
            int z = 2 + section * 5 - 1 + spiderOffsets[section];
            if (!isInterior(world, 1, 0, z)) continue;
            int X = wx(1, z), Y = wy(0), Z = wz(1, z);
            if (world.inChunk(X, Y, Z)) world.spawner(X, Y, Z, CAVE_SPIDER);
            return;
        }
    }

    private void placeDoubleLowerOrUpperSupport(WorldAccess world, int x, int y, int z) {
        int planks = world.id(BlockKey.PLANKS);
        if (block(world, x, y, z) == planks) fillPillarDownOrChainUp(world, BlockKey.LOG, x, y, z);
        if (block(world, x + 2, y, z) == planks) fillPillarDownOrChainUp(world, BlockKey.LOG, x + 2, y, z);
    }
}
