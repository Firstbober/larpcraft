package com.firstbober.larpcraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

import java.util.Random;

/**
 * The melon: {@code melon_top} on the top and bottom faces, {@code melon_side} around them. Each texture is
 * its own atlas sprite under StationAPI, so the two indices are held explicitly rather than derived from a
 * grid offset as Beta's pumpkin does. Drops nothing here: the slice item belongs to the Beta 1.8 food jar.
 */
public class MelonBlock extends Block {
    private int topTexture;

    public MelonBlock(int id) {
        super(id, 0, Material.PUMPKIN);
    }

    /** Called by the client once both sprites exist; {@code side} is the side sprite, {@code top} the cap sprite. */
    public void setTextures(int side, int top) {
        this.textureId = side;
        this.topTexture = top;
    }

    @Override
    public int getTexture(int side) {
        return side <= 1 ? topTexture : textureId;
    }

    @Override
    public int getTexture(int side, int meta) {
        return getTexture(side);
    }

    @Override
    public int getDroppedItemCount(Random random) {
        return 0;
    }
}
