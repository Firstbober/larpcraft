package com.firstbober.larpcraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

import java.util.Random;

/** A full block that drops nothing, as 26.4.1's mushroom stem and glass pane do without Silk Touch. */
public class NoDropBlock extends Block {
    public NoDropBlock(int id, int texture, Material material) {
        super(id, texture, material);
    }

    @Override
    public int getDroppedItemCount(Random random) {
        return 0;
    }
}
