package com.firstbober.larpcraft.blocks;

import com.firstbober.larpcraft.core.block.BlockStates;
import com.firstbober.larpcraft.core.block.MetaBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.TranslucentBlock;
import net.minecraft.block.material.Material;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.state.StateManager;
import net.modificationstation.stationapi.api.state.property.BooleanProperty;
import net.modificationstation.stationapi.api.state.property.Property;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

/**
 * Iron bars and the glass pane: a thin centred plate that connects to identical neighbours. Metadata bits 0–3
 * are the {@link #NORTH}, {@link #EAST}, {@link #SOUTH}, {@link #WEST} connections, so the baked model varies
 * with them through core's {@link MetaBlock} bridge, and {@link TranslucentBlock} hides the faces between
 * two of the same block.
 */
public class PaneBlock extends TranslucentBlock implements MetaBlock {
    public static final BooleanProperty NORTH = BooleanProperty.of("north");
    public static final BooleanProperty EAST = BooleanProperty.of("east");
    public static final BooleanProperty SOUTH = BooleanProperty.of("south");
    public static final BooleanProperty WEST = BooleanProperty.of("west");
    private static final List<BooleanProperty> PROPERTIES = List.of(NORTH, EAST, SOUTH, WEST);
    /** Metadata bits in the same order as the properties. */
    private static final int[] BITS = {1, 2, 4, 8};

    private final boolean drops;

    public PaneBlock(int id, int texture, Material material, boolean drops) {
        super(id, texture, material, true);
        this.drops = drops;
        setBoundingBox(0.4375F, 0.0F, 0.4375F, 0.5625F, 1.0F, 0.5625F);
        // StationAPI lists a boolean property's values as true first, so the default state would connect on every side.
        setDefaultState(stateFromMeta(0));
    }

    // --- MetaBlock: the four connection bits are the properties -------------------------------------------

    @Override
    public void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public BlockState stateFromMeta(int meta) {
        BlockState state = getDefaultState();
        for (int i = 0; i < PROPERTIES.size(); i++) {
            state = state.with(PROPERTIES.get(i), (meta & BITS[i]) != 0);
        }
        return state;
    }

    @Override
    public int metaFromState(BlockState state) {
        int meta = 0;
        for (int i = 0; i < PROPERTIES.size(); i++) {
            if (state.get(PROPERTIES.get(i))) meta |= BITS[i];
        }
        return meta;
    }

    @Override
    public Iterable<? extends Property<?>> metaProperties() {
        return PROPERTIES;
    }

    /** Reads the four neighbours and returns the metadata that records which are this same block. */
    public static int connections(World world, int x, int y, int z, int id) {
        return (world.getBlockId(x, y, z - 1) == id ? 1 : 0)
            | (world.getBlockId(x + 1, y, z) == id ? 2 : 0)
            | (world.getBlockId(x, y, z + 1) == id ? 4 : 0)
            | (world.getBlockId(x - 1, y, z) == id ? 8 : 0);
    }

    /** Refreshes the connection bits on placement and whenever a neighbour changes; server side only. */
    @Override
    public void onPlaced(World world, int x, int y, int z, int direction) {
        if (!world.isRemote) BlockStates.setMeta(world, x, y, z, this, connections(world, x, y, z, id));
    }

    @Override
    public void neighborUpdate(World world, int x, int y, int z, int id) {
        if (!world.isRemote) {
            int connections = connections(world, x, y, z, this.id);
            if (connections != world.getBlockMeta(x, y, z)) BlockStates.setMeta(world, x, y, z, this, connections);
        }
        super.neighborUpdate(world, x, y, z, id);
    }

    // --- Shape and drops -----------------------------------------------------------------------------------

    @Override
    public boolean isFullCube() {
        return false;
    }

    @Override
    public Box getCollisionShape(World world, int x, int y, int z) {
        return Box.createCached(x + 0.4375, y, z + 0.4375, x + 0.5625, y + 1.0, z + 0.5625);
    }

    /** Drawn on the translucent pass, like glass. The model itself selects the baked renderer. */
    @Environment(EnvType.CLIENT)
    @Override
    public int getRenderLayer() {
        return Block.GLASS.getRenderLayer();
    }

    /** 26.4.1: iron bars drop themselves; the glass pane drops nothing without Silk Touch, which Beta lacks. */
    @Override
    public int getDroppedItemCount(Random random) {
        return drops ? 1 : 0;
    }
}
