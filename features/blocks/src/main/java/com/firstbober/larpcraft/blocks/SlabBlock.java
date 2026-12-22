package com.firstbober.larpcraft.blocks;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.modificationstation.stationapi.api.block.CustomBlockItemFactoryProvider;

import java.util.function.IntFunction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.Random;

/** A bottom or top half slab of a base block. Metadata bit 0 selects the top half. */
public class SlabBlock extends Block implements CustomBlockItemFactoryProvider {
    private final Block base;

    /** {@code hardness} and {@code resistance} are passed in: 26.4.1 takes them from the base block, whose
     *  fields are protected to {@code net.minecraft.block} and so cannot be read from this package. */
    public SlabBlock(int id, Block base, float hardness, float resistance) {
        super(id, base.textureId, base.material);
        this.base = base;
        setHardness(hardness);
        setResistance(resistance);
        setSoundGroup(base.soundGroup);
        setOpacity(255);
    }

    @Override
    public int getTexture(int side, int meta) {
        return base.getTexture(side, 0);
    }

    @Override
    public int getTexture(int side) {
        return base.getTexture(side);
    }

    @Override
    public boolean isOpaque() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }

    /** Targets and draws the half the metadata names; the base {@code getBoundingBox} and {@code raycast} call this first. */
    @Override
    public void updateBoundingBox(BlockView view, int x, int y, int z) {
        boolean top = (view.getBlockMeta(x, y, z) & 1) != 0;
        setBoundingBox(0.0F, top ? 0.5F : 0.0F, 0.0F, 1.0F, top ? 1.0F : 0.5F, 1.0F);
    }

    /** Collision does not go through {@code updateBoundingBox}, so the half is selected here too. */
    @Override
    public Box getCollisionShape(World world, int x, int y, int z) {
        updateBoundingBox(world, x, y, z);
        return super.getCollisionShape(world, x, y, z);
    }

    @Override
    public void setupRenderBoundingBox() {
        setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }

    /** The slab's item carries its half as damage: {@code BlockItem#getPlacementMetadata} turns that into metadata. */
    @Override
    public IntFunction<BlockItem> getBlockItemFactory() {
        return SlabBlockItem::new;
    }

    @Override
    public int getDroppedItemId(int blockMeta, Random random) {
        return id;
    }

    @Override
    protected int getDroppedItemMeta(int blockMeta) {
        return blockMeta & 1;
    }
}
