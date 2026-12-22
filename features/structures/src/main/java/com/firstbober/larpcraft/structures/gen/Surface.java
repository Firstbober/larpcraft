package com.firstbober.larpcraft.structures.gen;

/** The seed-only terrain preview: the first free block above the terrain of a column, for any column. */
public interface Surface {
    int height(int x, int z);
}
