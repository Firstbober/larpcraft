package com.firstbober.larpcraft.mobs.entity;

import net.minecraft.block.Block;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

/** The Beta members of {@code #enderman_holdable}; the melon joins when {@code larpcraft-blocks} is installed. */
final class Holdable {
    private static final String BLOCKS_MOD = "larpcraft-blocks";
    private static Block melon;
    private static boolean melonResolved;

    static boolean isHoldable(Block block) {
        if (block == null) return false;
        return block == Block.DIRT || block == Block.GRASS_BLOCK || block == Block.SAND || block == Block.GRAVEL
            || block == Block.DANDELION || block == Block.ROSE || block == Block.BROWN_MUSHROOM || block == Block.RED_MUSHROOM
            || block == Block.TNT || block == Block.CACTUS || block == Block.CLAY || block == Block.PUMPKIN
            || block == melon();
    }

    private static Block melon() {
        if (!melonResolved) {
            melon = BlockRegistry.INSTANCE.get(Identifier.of(BLOCKS_MOD + ":melon"));
            melonResolved = true;
        }
        return melon;
    }

    private Holdable() {
    }
}
