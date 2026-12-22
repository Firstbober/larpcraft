package com.firstbober.larpcraft.blocks;

import com.firstbober.larpcraft.core.block.BlockStates;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Vines: a 1-pixel-thick climber on a wall, with no collision, like 26.4.1 {@code VineBlock}. Beta's ladder
 * supplies the facing-by-metadata convention (2 = +z, 3 = -z, 4 = +x, 5 = -x) and the support check;
 * {@link Climbable} makes them climbable because Beta's climb check names the ladder block alone. They do not spread.
 */
public class VineBlock extends Block implements Climbable {
    private static final float THICKNESS = 0.0625F;

    public VineBlock(int id, int texture) {
        super(id, texture, Material.PUMPKIN);
        setHardness(0.2F);
        setSoundGroup(DIRT_SOUND_GROUP);
        setBoundingBox(0.0F, 0.0F, 1.0F - THICKNESS, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean isOpaque() {
        return false;
    }

    @Override
    public boolean isFullCube() {
        return false;
    }

    @Override
    public Box getCollisionShape(World world, int x, int y, int z) {
        return null;
    }

    /**
     * Targets and draws the thin face against the wall the vine hangs on, per Beta's ladder metadata. The
     * base {@code getBoundingBox} and {@code raycast} both call this first, as they do for Beta's ladder.
     */
    @Override
    public void updateBoundingBox(net.minecraft.world.BlockView view, int x, int y, int z) {
        int meta = view.getBlockMeta(x, y, z);
        switch (meta) {
            case 2 -> setBoundingBox(0.0F, 0.0F, 1.0F - THICKNESS, 1.0F, 1.0F, 1.0F);
            case 3 -> setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, THICKNESS);
            case 4 -> setBoundingBox(1.0F - THICKNESS, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            case 5 -> setBoundingBox(0.0F, 0.0F, 0.0F, THICKNESS, 1.0F, 1.0F);
            default -> setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    @Override
    public void setupRenderBoundingBox() {
        setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        return world.shouldSuffocate(x, y, z + 1) || world.shouldSuffocate(x, y, z - 1)
            || world.shouldSuffocate(x + 1, y, z) || world.shouldSuffocate(x - 1, y, z);
    }

    @Override
    public void onPlaced(World world, int x, int y, int z, int direction) {
        int meta = switch (direction) {
            case 2 -> world.shouldSuffocate(x, y, z + 1) ? 2 : 0;
            case 3 -> world.shouldSuffocate(x, y, z - 1) ? 3 : 0;
            case 4 -> world.shouldSuffocate(x + 1, y, z) ? 4 : 0;
            case 5 -> world.shouldSuffocate(x - 1, y, z) ? 5 : 0;
            default -> 0;
        };
        BlockStates.setMeta(world, x, y, z, this, meta);
    }

    @Override
    public void neighborUpdate(World world, int x, int y, int z, int id) {
        int meta = world.getBlockMeta(x, y, z);
        boolean supported = switch (meta) {
            case 2 -> world.shouldSuffocate(x, y, z + 1);
            case 3 -> world.shouldSuffocate(x, y, z - 1);
            case 4 -> world.shouldSuffocate(x + 1, y, z);
            case 5 -> world.shouldSuffocate(x - 1, y, z);
            default -> false;
        };
        if (!supported) {
            dropStacks(world, x, y, z, meta);
            world.setBlock(x, y, z, 0);
        }
        super.neighborUpdate(world, x, y, z, id);
    }

    @Override
    public int getDroppedItemCount(java.util.Random random) {
        return 1;
    }
}
