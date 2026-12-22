package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.Metas;
import com.firstbober.larpcraft.structures.gen.WorldAccess;

/**
 * Writes one village piece's intersection with the decorated chunk: the plan's cells with their world
 * metadata, then what hangs outside the box, then the foundation below the floor. Streets follow the surface
 * per column instead of a plan.
 */
public final class VillageWriter {
    private VillageWriter() {
    }

    public static void write(VillagePiece piece, WorldAccess world) {
        if (piece.isStreet()) {
            writeStreet(piece, world);
            return;
        }
        Plan plan = new Plan(piece.width(), piece.height(), piece.depth());
        piece.plan(plan);

        for (int y = 0; y < plan.height(); y++) {
            for (int z = 0; z < plan.depth(); z++) {
                for (int x = 0; x < plan.width(); x++) {
                    BlockKey key = plan.key(x, y, z);
                    if (key == null || key == BlockKey.TORCH || key == BlockKey.LADDER) continue;
                    int X = piece.worldX(x, z), Y = piece.worldY(y), Z = piece.worldZ(x, z);
                    if (!world.inChunk(X, Y, Z)) continue;
                    int meta = plan.meta(x, y, z);
                    switch (key) {
                        case GLASS_PANE, IRON_BARS -> world.set(X, Y, Z, world.id(key), connections(piece, plan, x, y, z, key));
                        case WOODEN_STAIRS, COBBLESTONE_STAIRS -> world.set(X, Y, Z, world.id(key), Metas.stairs(piece.toWorld(dir(meta))));
                        case FURNACE -> world.set(X, Y, Z, world.id(key), Metas.furnace(piece.toWorld(dir(meta))));
                        case DOOR -> world.set(X, Y, Z, world.id(key), (meta == Plan.DOOR_UPPER ? 8 : 0) | Metas.door(piece.facing));
                        case CHEST -> world.chest(X, Y, Z, piece.loot());
                        default -> world.set(X, Y, Z, world.id(key), meta);
                    }
                }
            }
        }
        // After the walls: a torch needs the wall the plan gives it.
        for (int[] cell : plan.torches()) {
            int X = piece.worldX(cell[0], cell[2]), Y = piece.worldY(cell[1]), Z = piece.worldZ(cell[0], cell[2]);
            Dir wall = piece.toWorld(dir(cell[3]));
            int wallX = X + wall.stepX, wallZ = Z + wall.stepZ;
            if (world.inChunk(X, Y, Z) && world.inChunk(wallX, Y, wallZ) && world.sturdy(wallX, Y, wallZ)) {
                world.set(X, Y, Z, world.id(BlockKey.TORCH), Metas.torch(wall));
            }
        }
        for (int[] cell : plan.ladders()) {
            int X = piece.worldX(cell[0], cell[2]), Y = piece.worldY(cell[1]), Z = piece.worldZ(cell[0], cell[2]);
            if (world.inChunk(X, Y, Z)) world.set(X, Y, Z, world.id(BlockKey.LADDER), Metas.ladder(piece.toWorld(dir(cell[3]))));
        }
        for (int[] cell : plan.steps()) {
            int X = piece.worldX(cell[0], cell[2]), Y = piece.worldY(cell[1]), Z = piece.worldZ(cell[0], cell[2]);
            if (world.inChunk(X, Y, Z) && world.block(X, Y, Z) == 0 && world.sturdy(X, Y - 1, Z)) {
                world.set(X, Y, Z, world.id(BlockKey.COBBLESTONE_STAIRS), Metas.stairs(piece.toWorld(dir(cell[3]))));
            }
        }
        if (piece.fillsFoundation()) fillFoundation(piece, plan, world);
    }

    /** A street replaces the top block of each column with gravel and the one under it with cobblestone. */
    private static void writeStreet(VillagePiece piece, WorldAccess world) {
        for (int z = 0; z < piece.depth(); z++) {
            for (int x = 0; x < piece.width(); x++) {
                int X = piece.worldX(x, z), Z = piece.worldZ(x, z);
                int top = world.surface(X, Z) - 1;
                if (world.inChunk(X, top, Z)) world.set(X, top, Z, world.id(BlockKey.GRAVEL), 0);
                if (world.inChunk(X, top - 1, Z)) world.set(X, top - 1, Z, world.id(BlockKey.COBBLESTONE), 0);
            }
        }
    }

    /** From the floor layer down: air and liquid become the foundation until the first solid block. */
    private static void fillFoundation(VillagePiece piece, Plan plan, WorldAccess world) {
        int fill = world.id(piece.foundation());
        for (int z = 0; z < piece.depth(); z++) {
            for (int x = 0; x < piece.width(); x++) {
                int X = piece.worldX(x, z), Z = piece.worldZ(x, z);
                if (!world.inChunk(X, 0, Z)) continue;
                int floor = 0;
                while (floor < plan.height() && plan.key(x, floor, z) == null) floor++;
                if (floor == plan.height()) continue;
                int below = piece.worldY(floor) - 1;
                for (int y = below; y > 0 && (world.block(X, y, Z) == 0 || world.liquid(X, y, Z)); y--) {
                    world.set(X, y, Z, fill, 0);
                }
            }
        }
    }

    /** Panes and bars connect to identical neighbours of the same piece: bits from the plan, not the world. */
    private static int connections(VillagePiece piece, Plan plan, int x, int y, int z, BlockKey key) {
        int bits = 0;
        if (plan.sameKind(x, y, z - 1, key)) bits |= Metas.paneBit(piece.toWorld(Dir.NORTH));
        if (plan.sameKind(x + 1, y, z, key)) bits |= Metas.paneBit(piece.toWorld(Dir.EAST));
        if (plan.sameKind(x, y, z + 1, key)) bits |= Metas.paneBit(piece.toWorld(Dir.SOUTH));
        if (plan.sameKind(x - 1, y, z, key)) bits |= Metas.paneBit(piece.toWorld(Dir.WEST));
        return bits;
    }

    private static Dir dir(int ordinal) {
        return Dir.values()[ordinal];
    }
}
