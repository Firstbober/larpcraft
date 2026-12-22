package com.firstbober.larpcraft.blocks;

import com.firstbober.larpcraft.core.block.BlockStates;
import com.firstbober.larpcraft.core.block.MetaBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.state.StateManager;
import net.modificationstation.stationapi.api.state.property.BooleanProperty;
import net.modificationstation.stationapi.api.state.property.EnumProperty;
import net.modificationstation.stationapi.api.state.property.Property;
import net.modificationstation.stationapi.api.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

/**
 * A fence gate. Metadata bit 0 selects the axis it spans (0 = along x, 1 = along z); bit 4 opens it. Those
 * bits are also the {@link #AXIS} and {@link #OPEN} properties, so the baked model varies with them through
 * core's {@link MetaBlock} bridge.
 *
 * <p>Shapes from 26.4.1 {@code FenceGateBlock}: closed, the gate is a 4-pixel-thick plate 24 pixels tall
 * across the cell, like Beta's own 1.5-block fence; open, it has no collision at all and only its drawn
 * faces remain.
 */
public class FenceGateBlock extends Block implements MetaBlock {
    /** 26.4.1 SHAPE_COLLISION: 16 x 24 x 4 pixels, rotated to the facing axis. */
    private static final float THICKNESS = 0.25F;
    private static final float HEIGHT = 1.5F;

    /** The axis the gate's length runs along. Bit 0 of the metadata: x is 0, z is 1. */
    public static final EnumProperty<Direction.Axis> AXIS = EnumProperty.of("axis", Direction.Axis.class);
    public static final BooleanProperty OPEN = BooleanProperty.of("open");
    private static final List<Property<?>> PROPERTIES = List.of(AXIS, OPEN);

    public FenceGateBlock(int id, int texture) {
        super(id, texture, Material.WOOD);
        setHardness(2.0F);
        setResistance(3.0F);
        setSoundGroup(WOOD_SOUND_GROUP);
        // StationAPI lists a boolean property's values as true first, so the default state would be an open gate.
        setDefaultState(getDefaultState().with(AXIS, Direction.Axis.X).with(OPEN, false));
    }

    public static boolean isOpen(int meta) {
        return (meta & 4) != 0;
    }

    /** 26.4.1 FACING, stored as the axis the gate's length runs along. */
    public static boolean alongX(int meta) {
        return (meta & 1) == 0;
    }

    // --- MetaBlock: the metadata bits are the properties ---------------------------------------------------

    @Override
    public void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AXIS, OPEN);
    }

    @Override
    public BlockState stateFromMeta(int meta) {
        return getDefaultState().with(AXIS, alongX(meta) ? Direction.Axis.X : Direction.Axis.Z).with(OPEN, isOpen(meta));
    }

    @Override
    public int metaFromState(BlockState state) {
        return (state.get(AXIS) == Direction.Axis.Z ? 1 : 0) | (state.get(OPEN) ? 4 : 0);
    }

    @Override
    public Iterable<? extends Property<?>> metaProperties() {
        return PROPERTIES;
    }

    // --- Shape --------------------------------------------------------------------------------------------

    @Override
    public boolean isOpaque() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }

    /** Targets and draws the plate whatever the state; the base {@code getBoundingBox} and {@code raycast} call this first. */
    @Override
    public void updateBoundingBox(BlockView view, int x, int y, int z) {
        int meta = view.getBlockMeta(x, y, z);
        float low = 0.5F - THICKNESS / 2.0F;
        float high = 0.5F + THICKNESS / 2.0F;
        setBoundingBox(alongX(meta) ? 0.0F : low, 0.0F, alongX(meta) ? low : 0.0F,
            alongX(meta) ? 1.0F : high, HEIGHT, alongX(meta) ? high : 1.0F);
    }

    /** Null when open: Beta's world and entity code treats a null collision box as "nothing to collide with". */
    @Override
    public Box getCollisionShape(World world, int x, int y, int z) {
        updateBoundingBox(world, x, y, z);
        return isOpen(world.getBlockMeta(x, y, z)) ? null : super.getCollisionShape(world, x, y, z);
    }

    @Override
    public void setupRenderBoundingBox() {
        setBoundingBox(0.0F, 0.0F, 0.375F, 1.0F, HEIGHT, 0.625F);
    }

    // --- Behaviour ----------------------------------------------------------------------------------------

    @Override
    public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
        BlockStates.setMeta(world, x, y, z, this, world.getBlockMeta(x, y, z) ^ 4);
        world.worldEvent(player, 1003, x, y, z, 0);
        return true;
    }

    /**
     * The gate's length runs along the fence it joins, which is the axis perpendicular to the face clicked:
     * clicking a north or south face means the player stands on the z axis, so the gate spans x.
     */
    @Override
    public void onPlaced(World world, int x, int y, int z, int direction) {
        boolean spanX = direction == 2 || direction == 3;
        BlockStates.setMeta(world, x, y, z, this, spanX ? 0 : 1);
    }

    @Override
    public void neighborUpdate(World world, int x, int y, int z, int id) {
        if (!world.isRemote && !world.shouldSuffocate(x, y - 1, z)) {
            dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
            world.setBlock(x, y, z, 0);
        }
        super.neighborUpdate(world, x, y, z, id);
    }
}
