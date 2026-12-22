package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.LootStack;
import com.firstbober.larpcraft.structures.gen.Piece;

/**
 * One piece of a village. Local coordinates: {@code x} across the front, {@code z} from the front in,
 * {@code y} from the floor layer, which stands one below the piece's ground level (the first free block
 * above the terrain). Every piece but a street fills air and liquid below its floor down to the first solid block.
 */
public abstract class VillagePiece extends Piece {
    /** Position in the village's list; seeds the piece's own draws. */
    public final int index;

    protected VillagePiece(int index, Dir facing, Box box, int depth) {
        super(box, facing, depth);
        if (facing == null) throw new IllegalArgumentException("a village piece faces a side");
        this.index = index;
    }

    /** The ground level: the first free block above the terrain at the piece's site. */
    public final int ground() {
        return box.minY + 1;
    }

    public final int width() {
        return facing.isZAxis() ? box.xSpan() : box.zSpan();
    }

    public final int height() {
        return box.ySpan();
    }

    public final int depth() {
        return facing.isZAxis() ? box.zSpan() : box.xSpan();
    }


    /** Lays the piece out in its own coordinates. */
    public abstract void plan(Plan plan);

    public boolean isStreet() {
        return false;
    }

    public boolean fillsFoundation() {
        return true;
    }

    public BlockKey foundation() {
        return BlockKey.COBBLESTONE;
    }

    /** The chest's contents when the piece has a chest, 27 slots. */
    public LootStack[] loot() {
        return null;
    }

    // --- local to world ----------------------------------------------------------------------------------------

    public final int worldX(int lx, int lz) {
        return switch (facing) {
            case NORTH -> box.minX + lx;
            case SOUTH -> box.maxX - lx;
            case EAST -> box.maxX - lz;
            default -> box.minX + lz;
        };
    }

    public final int worldZ(int lx, int lz) {
        return switch (facing) {
            case NORTH -> box.minZ + lz;
            case SOUTH -> box.maxZ - lz;
            case EAST -> box.minZ + lx;
            default -> box.maxZ - lx;
        };
    }

    public final int worldY(int ly) {
        return box.minY + ly;
    }

    /** The world direction a local direction points in. */
    public final Dir toWorld(Dir local) {
        return switch (facing) {
            case NORTH -> local;
            case SOUTH -> local.opposite();
            case EAST -> local.clockwise();
            default -> local.counterClockwise();
        };
    }
}
