package com.firstbober.larpcraft.structures.gen.mineshaft;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.Piece;
import com.firstbober.larpcraft.structures.gen.WorldAccess;

import java.util.Random;

/**
 * One part of an abandoned mineshaft. Local coordinates map onto the box through the facing exactly as 26.4.1's
 * {@code StructurePiece#getWorldX/Y/Z}; a room and a crossing have no facing and use world coordinates.
 */
public abstract class MineshaftPiece extends Piece {
    protected MineshaftPiece(Box box, Dir facing, int depth) {
        super(box, facing, depth);
    }

    /** Grows the branches that leave this piece, in the order the reference draws them. */
    public abstract void addChildren(MineshaftPiece start, Mineshaft builder, Random random);

    /** Writes this piece's part of the chunk the access clips to from its assembly-time random streams. */
    public abstract void postProcess(WorldAccess world);

    // --- local to world ----------------------------------------------------------------------------------------

    protected final int wx(int x, int z) {
        if (facing == null) return x;
        return switch (facing) {
            case NORTH, SOUTH -> box.minX + x;
            case WEST -> box.maxX - z;
            default -> box.minX + z;
        };
    }

    protected final int wy(int y) {
        return facing == null ? y : y + box.minY;
    }

    protected final int wz(int x, int z) {
        if (facing == null) return z;
        return switch (facing) {
            case NORTH -> box.maxZ - z;
            case SOUTH -> box.minZ + z;
            default -> box.minZ + x;
        };
    }

    /** The world direction of local +z: where the piece extends. */
    protected final Dir localZ() {
        if (facing == null) return Dir.SOUTH;
        return switch (facing) {
            case NORTH -> Dir.NORTH;
            case SOUTH -> Dir.SOUTH;
            case WEST -> Dir.WEST;
            default -> Dir.EAST;
        };
    }

    protected final Dir localX() {
        return facing == Dir.WEST || facing == Dir.EAST ? Dir.SOUTH : Dir.EAST;
    }

    // --- clipped access ----------------------------------------------------------------------------------------

    protected final boolean in(WorldAccess world, int x, int y, int z) {
        return world.inChunk(wx(x, z), wy(y), wz(x, z));
    }

    /** Air outside the chunk, as 26.4.1's {@code getBlock} with the chunk box. */
    protected final int block(WorldAccess world, int x, int y, int z) {
        int X = wx(x, z), Y = wy(y), Z = wz(x, z);
        return world.inChunk(X, Y, Z) ? world.block(X, Y, Z) : 0;
    }

    private boolean canBeReplaced(WorldAccess world, int x, int y, int z) {
        int id = block(world, x, y, z);
        return id != world.id(BlockKey.PLANKS) && id != world.id(BlockKey.LOG) && id != world.id(BlockKey.FENCE);
    }

    /** {@code placeBlock}: only inside the chunk, and only where shaft blocks may go. */
    protected final void place(WorldAccess world, BlockKey key, int meta, int x, int y, int z) {
        if (in(world, x, y, z) && canBeReplaced(world, x, y, z)) {
            world.set(wx(x, z), wy(y), wz(x, z), world.id(key), meta);
        }
    }

    /** A direct write in local coordinates, as {@code level.setBlock} in the reference. */
    protected final void set(WorldAccess world, BlockKey key, int meta, int x, int y, int z) {
        if (in(world, x, y, z)) world.set(wx(x, z), wy(y), wz(x, z), world.id(key), meta);
    }

    /**
     * {@code isInterior}: the cell is under the generation-time surface. Decided from the preview alone, so a
     * cell outside the chunk answers the same in every chunk.
     */
    protected final boolean isInterior(WorldAccess world, int x, int y, int z) {
        int X = wx(x, z), Y = wy(y) + 1, Z = wz(x, z);
        return Y <= WorldAccess.MAX_Y && Y < world.surface(X, Z);
    }

    /** {@code isSupportingBox}: the cells above the wall tops are not air (air outside the chunk). */
    protected final boolean isSupportingBox(WorldAccess world, int x0, int x1, int y1, int z) {
        for (int x = x0; x <= x1; x++) {
            if (block(world, x, y1 + 1, z) == 0) return false;
        }
        return true;
    }

    /** {@code isInInvalidLocation}: a piece writes nothing into a chunk holding liquid in its box grown by one. */
    protected final boolean isInInvalidLocation(WorldAccess world) {
        int x0 = Math.max(box.minX - 1, world.chunkMinX());
        int y0 = Math.max(box.minY - 1, WorldAccess.MIN_Y);
        int z0 = Math.max(box.minZ - 1, world.chunkMinZ());
        int x1 = Math.min(box.maxX + 1, world.chunkMinX() + 15);
        int y1 = Math.min(box.maxY + 1, WorldAccess.MAX_Y);
        int z1 = Math.min(box.maxZ + 1, world.chunkMinZ() + 15);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (world.liquid(x, y0, z) || world.liquid(x, y1, z)) return true;
            }
        }
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                if (world.liquid(x, y, z0) || world.liquid(x, y, z1)) return true;
            }
        }
        for (int z = z0; z <= z1; z++) {
            for (int y = y0; y <= y1; y++) {
                if (world.liquid(x0, y, z) || world.liquid(x1, y, z)) return true;
            }
        }
        return false;
    }

    // --- the reference's box helpers -----------------------------------------------------------------------------

    protected final void generateBox(WorldAccess world, int x0, int y0, int z0, int x1, int y1, int z1,
                                     BlockKey edge, BlockKey fill, boolean skipAir) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (!skipAir || block(world, x, y, z) != 0) {
                        boolean inside = y != y0 && y != y1 && x != x0 && x != x1 && z != z0 && z != z1;
                        place(world, inside ? fill : edge, 0, x, y, z);
                    }
                }
            }
        }
    }

    protected final void generateMaybeBox(WorldAccess world, Random random, float probability,
                                          int x0, int y0, int z0, int x1, int y1, int z1,
                                          BlockKey edge, BlockKey fill, boolean skipAir, boolean hasToBeInside) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (!(random.nextFloat() > probability)
                        && (!skipAir || block(world, x, y, z) != 0)
                        && (!hasToBeInside || isInterior(world, x, y, z))) {
                        boolean inside = y != y0 && y != y1 && x != x0 && x != x1 && z != z0 && z != z1;
                        place(world, inside ? fill : edge, 0, x, y, z);
                    }
                }
            }
        }
    }

    protected final void maybeGenerateBlock(WorldAccess world, Random random, float probability,
                                            int x, int y, int z, BlockKey key, int meta) {
        if (random.nextFloat() < probability) place(world, key, meta, x, y, z);
    }

    protected final void generateUpperHalfSphere(WorldAccess world, int x0, int y0, int z0, int x1, int y1, int z1,
                                                 BlockKey key) {
        float diagX = x1 - x0 + 1;
        float diagY = y1 - y0 + 1;
        float diagZ = z1 - z0 + 1;
        float cx = x0 + diagX / 2.0F;
        float cz = z0 + diagZ / 2.0F;
        for (int y = y0; y <= y1; y++) {
            float ny = (y - y0) / diagY;
            for (int x = x0; x <= x1; x++) {
                float nx = (x - cx) / (diagX * 0.5F);
                for (int z = z0; z <= z1; z++) {
                    float nz = (z - cz) / (diagZ * 0.5F);
                    float dist = nx * nx + ny * ny + nz * nz;
                    if (dist <= 1.05F) place(world, key, 0, x, y, z);
                }
            }
        }
    }

    /** {@code setPlanksBlock}: planks under the piece wherever the ground has no solid top. */
    protected final void setPlanksBlock(WorldAccess world, int x, int y, int z) {
        if (isInterior(world, x, y, z)) {
            int X = wx(x, z), Y = wy(y), Z = wz(x, z);
            if (world.inChunk(X, Y, Z) && !world.sturdy(X, Y, Z)) world.set(X, Y, Z, world.id(BlockKey.PLANKS), 0);
        }
    }

    private boolean replaceableByStructures(WorldAccess world, int X, int Y, int Z) {
        return world.block(X, Y, Z) == 0 || world.liquid(X, Y, Z);
    }

    /**
     * {@code fillPillarDownOrChainUp}: the support stands on a log pillar reaching the ground within 20 blocks,
     * or hangs from a fence and a column of fences up to the ceiling within 50 (Beta has no chain).
     */
    protected final void fillPillarDownOrChainUp(WorldAccess world, BlockKey pillar, int x, int y, int z) {
        int X = wx(x, z), worldY = wy(y), Z = wz(x, z);
        if (!world.inChunk(X, worldY, Z)) return;
        int distance = 1;
        boolean checkBelow = true;
        for (boolean checkAbove = true; checkBelow || checkAbove; distance++) {
            if (checkBelow) {
                int below = worldY - distance;
                boolean emptyBelow = replaceableByStructures(world, X, below, Z)
                    && world.block(X, below, Z) != world.id(BlockKey.LAVA);
                if (!emptyBelow && world.sturdy(X, below, Z)) {
                    for (int pillarY = below + 1; pillarY < worldY; pillarY++) {
                        world.set(X, pillarY, Z, world.id(pillar), 0);
                    }
                    return;
                }
                checkBelow = distance <= 20 && emptyBelow && below > WorldAccess.MIN_Y + 1;
            }
            if (checkAbove) {
                int above = worldY + distance;
                boolean emptyAbove = replaceableByStructures(world, X, above, Z);
                if (!emptyAbove && world.canHangFrom(X, above, Z)) {
                    world.set(X, worldY + 1, Z, world.id(BlockKey.FENCE), 0);
                    for (int chainY = worldY + 2; chainY < worldY + distance; chainY++) {
                        world.set(X, chainY, Z, world.id(BlockKey.FENCE), 0);
                    }
                    return;
                }
                checkAbove = distance <= 50 && emptyAbove && above < WorldAccess.MAX_Y;
            }
        }
    }
}
