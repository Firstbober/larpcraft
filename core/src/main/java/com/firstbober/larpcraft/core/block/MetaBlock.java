package com.firstbober.larpcraft.core.block;

import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.state.StateManager;
import net.modificationstation.stationapi.api.state.property.Property;

/**
 * A block whose Beta metadata encodes block-state properties.
 *
 * <p>StationAPI 2.0.0-alpha.6.5 carries a block's identity through {@code BlockState} but never folds Beta's
 * four metadata bits into it: every world lookup returns {@code getDefaultState()}. A block that implements
 * this contract declares the properties its metadata holds and translates both ways, and core's lookup hook
 * ({@link BlockStates}) returns the state the metadata names. Baked models, particles and overlays then vary
 * by state exactly as they do in modern Minecraft.
 *
 * <p>Declare the properties in {@link #appendProperties} from static constants: StationAPI calls that method
 * from {@code Block}'s constructor, before a subclass's own fields exist.
 */
public interface MetaBlock {
    /** Adds every property this block's metadata encodes. */
    void appendProperties(StateManager.Builder<net.minecraft.block.Block, BlockState> builder);

    /** The state named by a metadata value. Bits the properties do not cover are ignored. */
    BlockState stateFromMeta(int meta);

    /** The metadata a state stores. Must satisfy {@code stateFromMeta(metaFromState(s)).equals(s)}. */
    int metaFromState(BlockState state);

    /** The properties this block declares, for callers that map values without knowing the block. */
    Iterable<? extends Property<?>> metaProperties();

    /** Reads one property's value out of a metadata value, or null when the block does not declare it. */
    default <T extends Comparable<T>> T metaValue(Property<T> property, int meta) {
        return stateFromMeta(meta).get(property);
    }
}
