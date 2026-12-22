package com.firstbober.larpcraft.smoke;

import com.firstbober.larpcraft.core.Features;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Content registration checks for the dedicated-server and client smokes. A jar that registers content
 * adds one method here; the dispatcher calls it after warm-up, when every registry event has run.
 */
public final class ContentChecks {
    private static final String BLOCKS_MOD = "larpcraft-blocks";

    /** The block paths {@code larpcraft-blocks} must have registered. */
    private static final List<String> BLOCKS = List.of(
        "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks",
        "stone_brick_stairs", "brick_stairs", "stone_brick_slab", "brick_slab",
        "iron_bars", "glass_pane", "oak_fence_gate", "vine",
        "melon", "red_mushroom_block", "brown_mushroom_block", "mushroom_stem");

    /** Vanilla blocks whose item must keep the block's own id: pick block and drops rely on it. */
    private static final List<Block> VANILLA_BLOCK_ITEMS = List.of(Block.STONE, Block.DIRT, Block.SLAB, Block.GLASS);

    private ContentChecks() {
    }

    /**
     * Every block and block item of every selected content jar resolves by identifier and owns a numeric ID no
     * vanilla entry uses. Vanilla Beta 1.7.3 stops at 255 blocks and 1023 items; StationAPI starts new blocks
     * at 256.
     */
    public static List<String> failures() {
        List<String> failures = new ArrayList<>();
        failures.addAll(ToggleContentChecks.failures());
        if (Features.isInitialized(BLOCKS_MOD)) failures.addAll(blockFailures());
        // Each jar's own checks name its classes, so they are only linked when the jar is on the classpath.
        if (Features.isEnabled("larpcraft-food")) failures.addAll(com.firstbober.larpcraft.smoke.food.FOODContentChecks.failures());
        if (Features.isEnabled("larpcraft-biomes")) failures.addAll(com.firstbober.larpcraft.smoke.biomes.BIOMESContentChecks.failures());
        if (Features.isEnabled("larpcraft-mobs")) failures.addAll(com.firstbober.larpcraft.smoke.mobs.MOBSContentChecks.failures());
        if (Features.isEnabled("larpcraft-structures")) failures.addAll(com.firstbober.larpcraft.smoke.structures.STRUCTURESContentChecks.failures());
        return failures;
    }

    private static List<String> blockFailures() {
        List<String> failures = new ArrayList<>();
        Set<Integer> blockIds = new HashSet<>();
        Set<Integer> itemIds = new HashSet<>();
        for (String path : BLOCKS) {
            Identifier id = Identifier.of(BLOCKS_MOD + ":" + path);
            Block block = BlockRegistry.INSTANCE.get(id);
            if (block == null) {
                failures.add(BLOCKS_MOD + " did not register " + id);
                continue;
            }
            Item item = ItemRegistry.INSTANCE.get(id);
            if (block.id < 256) failures.add(id + " took vanilla block id " + block.id);
            if (!blockIds.add(block.id)) failures.add(id + " shares block id " + block.id);
            if (item == null || item != block.asItem()) failures.add(id + " has no block item under its identifier");
            else if (item.id <= 1023) failures.add(id + " took vanilla item id " + item.id);
            else if (!itemIds.add(item.id)) failures.add(id + " shares item id " + item.id);
        }
        for (Block block : VANILLA_BLOCK_ITEMS) {
            if (block.asItem().id != block.id) {
                failures.add("vanilla " + block.getTranslationKey() + " item id " + block.asItem().id + " differs from block id " + block.id);
            }
        }
        return failures;
    }
}
