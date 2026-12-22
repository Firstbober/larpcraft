package dev.larpest.core.block;

import net.minecraft.block.Block;
import net.modificationstation.stationapi.api.block.BlockState;

/**
 * Core's single bridge between Beta metadata and {@code BlockState}.
 *
 * <p>Every real world, chunk-cache and client lookup funnels into one method, {@code FlattenedChunk#getBlockState},
 * which returns the block's default state whatever the metadata. Core's mixin there calls the
 * {@link MetaBlock}; a plain block keeps the default, and a {@code MetaBlock} gets the state its metadata names.
 * One injection point serves every consumer: baked models, particles, overlays and any a later jar adds.
 */
public final class BlockStates {
    private BlockStates() {
    }

    /** The state a block's metadata value names: the metadata-derived state for a {@link MetaBlock}, else the default. */
    public static BlockState forMeta(Block block, int meta) {
        return block instanceof MetaBlock metaBlock ? metaBlock.stateFromMeta(meta) : block.getDefaultState();
    }

    /** The metadata a state stores: the {@link MetaBlock}'s own encoding, else 0. */
    public static int metaFor(BlockState state) {
        return state.getBlock() instanceof MetaBlock metaBlock ? metaBlock.metaFromState(state) : 0;
    }
}
