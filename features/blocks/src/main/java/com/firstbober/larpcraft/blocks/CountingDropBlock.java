package com.firstbober.larpcraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

import java.util.Random;

/** A full block that drops a clamped draw of another item, as 26.4.1's mushroom caps do. */
public class CountingDropBlock extends Block {
    private final int droppedItemId;

    public CountingDropBlock(int id, int texture, Material material, int droppedItemId) {
        super(id, texture, material);
        this.droppedItemId = droppedItemId;
    }

    @Override
    public int getDroppedItemId(int blockMeta, Random random) {
        return droppedItemId;
    }

    @Override
    public int getDroppedItemCount(Random random) {
        return Drops.mushroomCap(random);
    }
}
