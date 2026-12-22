package com.firstbober.larpcraft.mobs.block;

import com.firstbober.larpcraft.mobs.entity.SilverfishEntity;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.block.BeforeBlockRemoved;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.registry.Registry;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

/**
 * An infested block of 26.4.1 over its host: half the host's destroy time, blast resistance 0.75, no
 * correct tool required, no drops, and a silverfish released wherever it is removed.
 */
public class InfestedBlock extends Block implements BeforeBlockRemoved {
    private static final Map<Block, InfestedBlock> BY_HOST = new IdentityHashMap<>();
    private static final float RESISTANCE = 0.75F;

    private final Block host;

    public InfestedBlock(Block host) {
        super(Registry.AUTO_ID, host.material);
        this.host = host;
        this.setHardness(host.getHardness() / 2.0F).setResistance(RESISTANCE).setSoundGroup(host.soundGroup);
        BY_HOST.put(host, this);
    }

    public Block host() {
        return this.host;
    }

    /** The infested variant of a host block, or null when the block has none. */
    public static InfestedBlock infested(Block block) {
        return BY_HOST.get(block);
    }

    public static boolean isHost(Block block) {
        return block != null && BY_HOST.containsKey(block);
    }

    /** StationAPI routes every dig through this: the host's time halved, always at the harvestable rate. */
    @Override
    public float calcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
        return player.getBlockBreakingSpeed(world, pos, state) / this.hardness / 30.0F;
    }

    /** Beta's interaction manager uses this legacy hook instead of the StationAPI block-state delta. */
    @Override
    public float getHardness(PlayerEntity player) {
        return player.getBlockBreakingSpeed(this) / this.hardness / 30.0F;
    }

    /** The host's item only comes with Silk Touch, which Beta has no carrier for. */
    @Override
    public int getDroppedItemId(int blockMeta, Random random) {
        return 0;
    }

    @Override
    public int getDroppedItemCount(Random random) {
        return 0;
    }

    /** A silverfish appears at the block's centre on its floor, facing south, with the spawn animation. */
    @Override
    public void beforeBlockRemoved(World world, int x, int y, int z) {
        if (world.isRemote) return;
        SilverfishEntity silverfish = new SilverfishEntity(world);
        silverfish.setPositionAndAngles(x + 0.5, y, z + 0.5, 0.0F, 0.0F);
        world.spawnEntity(silverfish);
        silverfish.animateSpawn();
    }
}
