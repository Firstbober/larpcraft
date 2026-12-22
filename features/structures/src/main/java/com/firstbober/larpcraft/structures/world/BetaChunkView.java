package com.firstbober.larpcraft.structures.world;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.LootStack;
import com.firstbober.larpcraft.structures.gen.LootTables;
import com.firstbober.larpcraft.structures.gen.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.world.StationFlatteningWorld;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** The chunk being decorated as a {@link WorldAccess}: reads and writes clipped to it, surfaces from the preview. */
final class BetaChunkView implements WorldAccess {
    private final World world;
    private final int minX;
    private final int minZ;
    private final TerrainPreview terrain;
    private final Map<Integer, Integer> overlay;

    BetaChunkView(World world, int chunkX, int chunkZ, TerrainPreview terrain, boolean seedOnlyReads) {
        this.world = world;
        minX = chunkX * 16;
        minZ = chunkZ * 16;
        this.terrain = terrain;
        overlay = seedOnlyReads ? new HashMap<>() : null;
    }

    @Override
    public boolean inChunk(int x, int y, int z) {
        return x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16 && y >= MIN_Y && y <= MAX_Y;
    }

    @Override
    public int chunkMinX() {
        return minX;
    }

    @Override
    public int chunkMinZ() {
        return minZ;
    }

    @Override
    public int block(int x, int y, int z) {
        if (!inChunk(x, y, z)) return 0;
        if (overlay == null) return world.getBlockId(x, y, z);
        Integer placed = overlay.get(index(x, y, z));
        return placed == null ? terrain.block(x, y, z) : placed;
    }

    /**
     * {@code World#setBlockWithoutNotifyingNeighbors}, whose chunk write runs the block's own placement. A torch
     * picks its wall itself there, so the requested wall metadata is restored afterwards.
     */
    @Override
    public void set(int x, int y, int z, int id, int meta) {
        if (!inChunk(x, y, z)) return;
        if (id >= 256) {
            ((StationFlatteningWorld) world).setBlockStateWithoutNotifyingNeighbors(
                x, y, z, Block.BLOCKS[id].getDefaultState(), meta);
        } else {
            world.setBlockWithoutNotifyingNeighbors(x, y, z, id, meta);
        }
        if (id == Block.TORCH.id && meta != 0 && world.getBlockMeta(x, y, z) != meta) {
            world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, meta);
        }
        if (overlay != null) overlay.put(index(x, y, z), id);
    }

    @Override
    public boolean sturdy(int x, int y, int z) {
        if (!inChunk(x, y, z)) return false;
        if (overlay == null) return world.shouldSuffocate(x, y, z);
        int id = block(x, y, z);
        Block block = id >= 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null;
        return block != null && block.material.suffocates() && block.isFullCube();
    }

    @Override
    public boolean canHangFrom(int x, int y, int z) {
        if (!sturdy(x, y, z)) return false;
        int id = block(x, y, z);
        return id != Block.SAND.id && id != Block.GRAVEL.id;
    }

    @Override
    public boolean liquid(int x, int y, int z) {
        if (!inChunk(x, y, z)) return false;
        if (overlay == null) {
            Material material = world.getMaterial(x, y, z);
            return material == Material.WATER || material == Material.LAVA;
        }
        int id = block(x, y, z);
        Block block = id >= 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null;
        return block != null && (block.material == Material.WATER || block.material == Material.LAVA);
    }

    private int index(int x, int y, int z) {
        return (x - minX) << 11 | (z - minZ) << 7 | y;
    }

    @Override
    public int surface(int x, int z) {
        return terrain.height(x, z);
    }

    @Override
    public int id(BlockKey key) {
        return BetaBlockIds.id(key);
    }

    @Override
    public void chestMinecart(int x, int y, int z, long lootSeed) {
        if (!inChunk(x, y, z)) return;
        MinecartEntity cart = new MinecartEntity(world, x + 0.5, y + 0.5, z + 0.5, 1);
        fill(cart, LootTables.mineshaft(new Random(lootSeed), BetaLoot.melonSeeds()));
        world.spawnEntity(cart);
    }

    @Override
    public void spawner(int x, int y, int z, String entityId) {
        if (!inChunk(x, y, z) || !Features.isEnabled("larpcraft-mobs")) return;
        world.setBlockWithoutNotifyingNeighbors(x, y, z, Block.SPAWNER.id, 0);
        if (overlay != null) overlay.put(index(x, y, z), Block.SPAWNER.id);
        if (world.getBlockEntity(x, y, z) instanceof MobSpawnerBlockEntity spawner) spawner.setSpawnedEntityId(entityId);
    }

    @Override
    public void chest(int x, int y, int z, LootStack[] slots) {
        if (!inChunk(x, y, z)) return;
        world.setBlockWithoutNotifyingNeighbors(x, y, z, Block.CHEST.id, 0);
        if (world.getBlockEntity(x, y, z) instanceof ChestBlockEntity chest) fill(chest, slots);
    }

    private static void fill(net.minecraft.inventory.Inventory inventory, LootStack[] slots) {
        for (int slot = 0; slot < slots.length; slot++) {
            ItemStack stack = slots[slot] == null ? null : BetaLoot.stack(slots[slot]);
            if (stack != null) inventory.setStack(slot, stack);
        }
    }
}
