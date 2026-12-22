package com.firstbober.larpcraft.biomes;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.GrassBlock;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Mycelium, Beta 1.7.3's grass block with 26.4.1's {@code SpreadingSnowyBlock} behaviour: it dies into dirt
 * when covered, spreads onto neighbouring dirt in light, and drops dirt. Beta has no Silk Touch, so survival
 * never gets the block itself. Untinted, as in 26.4.1: neither a colour multiplier nor a tint index.
 */
public class MyceliumBlock extends GrassBlock {
    /** 26.4.1 makes four spread attempts per random tick where Beta's grass makes one. */
    private static final int SPREAD_ATTEMPTS = 4;

    private int topTexture;

    public MyceliumBlock(int id) {
        super(id);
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

    @Environment(EnvType.CLIENT)
    @Override
    public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
        return getTexture(side);
    }

    @Environment(EnvType.CLIENT)
    @Override
    public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
        return 0xffffff;
    }

    @Override
    public void onTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        if (world.getLightLevel(x, y + 1, z) < 4 && Block.BLOCKS_LIGHT_OPACITY[world.getBlockId(x, y + 1, z)] > 2) {
            if (random.nextInt(4) != 0) return;
            world.setBlock(x, y, z, Block.DIRT.id);
        } else if (world.getLightLevel(x, y + 1, z) >= 9) {
            for (int attempt = 0; attempt < SPREAD_ATTEMPTS; attempt++) {
                int targetX = x + random.nextInt(3) - 1;
                int targetY = y + random.nextInt(5) - 3;
                int targetZ = z + random.nextInt(3) - 1;
                int above = world.getBlockId(targetX, targetY + 1, targetZ);
                if (world.getBlockId(targetX, targetY, targetZ) == Block.DIRT.id
                    && world.getLightLevel(targetX, targetY + 1, targetZ) >= 4
                    && Block.BLOCKS_LIGHT_OPACITY[above] <= 2) {
                    world.setBlock(targetX, targetY, targetZ, id);
                }
            }
        }
    }
}
