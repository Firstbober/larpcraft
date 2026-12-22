package com.firstbober.larpcraft.biomes;

import net.minecraft.world.World;

/**
 * The world a {@code BiomeSource} samples for. Beta's class keeps only its noise and loses the seed, which
 * the swamp's grass colour needs; {@link BiomeSourceMixin} implements this on every source.
 */
public interface BiomeSourceWorld {
    World larpcraft$world();
}
