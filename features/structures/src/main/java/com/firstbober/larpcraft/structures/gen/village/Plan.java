package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Dir;

import java.util.ArrayList;
import java.util.List;

/**
 * What a village piece writes, in its own coordinates: {@code x} across the front, {@code z} from the front in,
 * {@code y} from the floor layer up. A cell left null is not touched, so terrain above a piece stays as it is.
 * Directional cells hold the local direction they face or lean on; the writer turns them into world metadata.
 */
public final class Plan {
    /** Door cells: the lower half's metadata marks the pair. */
    public static final int DOOR_LOWER = 1;
    public static final int DOOR_UPPER = 2;

    private final int width;
    private final int height;
    private final int depth;
    private final BlockKey[] keys;
    private final int[] metas;
    /** Torches and ladders may lean on a wall outside the box, steps may stand outside it: all in free cells. */
    private final List<int[]> torches = new ArrayList<>();
    private final List<int[]> ladders = new ArrayList<>();
    private final List<int[]> steps = new ArrayList<>();

    public Plan(int width, int height, int depth) {
        this.width = width;
        this.height = height;
        this.depth = depth;
        keys = new BlockKey[width * height * depth];
        metas = new int[keys.length];
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int depth() {
        return depth;
    }

    public void set(int x, int y, int z, BlockKey key, int meta) {
        int i = index(x, y, z);
        keys[i] = key;
        metas[i] = meta;
    }

    public void clear(int x, int y, int z) {
        set(x, y, z, BlockKey.AIR, 0);
    }

    public BlockKey key(int x, int y, int z) {
        return keys[index(x, y, z)];
    }

    public int meta(int x, int y, int z) {
        return metas[index(x, y, z)];
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockKey key, int meta) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) set(x, y, z, key, meta);
            }
        }
    }

    /** Clears a box: interior air, a doorway, an open yard. */
    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, BlockKey.AIR, 0);
    }

    /** A wooden door standing on {@code y}, its panel in the front wall. */
    public void door(int x, int y, int z) {
        set(x, y, z, BlockKey.DOOR, DOOR_LOWER);
        set(x, y + 1, z, BlockKey.DOOR, DOOR_UPPER);
    }

    /** A torch on the wall in the given local direction of its cell; skipped where that wall is not solid. */
    public void torch(int x, int y, int z, Dir wall) {
        torches.add(new int[]{x, y, z, wall.ordinal()});
    }

    /** A ladder leaning on the wall in the given local direction of its cell. */
    public void ladder(int x, int y, int z, Dir wall) {
        ladders.add(new int[]{x, y, z, wall.ordinal()});
    }

    public List<int[]> torches() {
        return torches;
    }

    public List<int[]> ladders() {
        return ladders;
    }

    /** Stairs rising toward the given local direction. */
    public void stairs(int x, int y, int z, BlockKey key, Dir ascend) {
        set(x, y, z, key, ascend.ordinal());
    }

    public void furnace(int x, int y, int z, Dir front) {
        set(x, y, z, BlockKey.FURNACE, front.ordinal());
    }

    /** A cobblestone step outside a doorway, placed only where the cell is air over solid ground. */
    public void step(int x, int y, int z, Dir ascend) {
        steps.add(new int[]{x, y, z, ascend.ordinal()});
    }

    public List<int[]> steps() {
        return steps;
    }

    /** Whether the horizontal neighbour is the same kind of pane or bars, for the connection bits. */
    public boolean sameKind(int x, int y, int z, BlockKey key) {
        return x >= 0 && x < width && z >= 0 && z < depth && y >= 0 && y < height && keys[index(x, y, z)] == key;
    }

    private int index(int x, int y, int z) {
        if (x < 0 || x >= width || y < 0 || y >= height || z < 0 || z >= depth) {
            throw new IndexOutOfBoundsException("cell " + x + "," + y + "," + z + " outside " + width + "x" + height + "x" + depth);
        }
        return (y * depth + z) * width + x;
    }
}
