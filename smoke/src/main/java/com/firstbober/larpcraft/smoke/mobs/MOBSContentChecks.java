package com.firstbober.larpcraft.smoke.mobs;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.block.InfestedBlock;
import com.firstbober.larpcraft.core.Features;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.item.Item;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Registry and host checks for the entities, pearl item and infested blocks in the mobs jar. */
public final class MOBSContentChecks {
    private static final String MOD_ID = "larpcraft-mobs";
    private static final String BLOCKS_MOD_ID = "larpcraft-blocks";
    private static final String[] ENTITIES = {"enderman", "cave_spider", "silverfish", "ender_pearl"};

    private MOBSContentChecks() {
    }

    public static List<String> failures() {
        List<String> failures = new ArrayList<>();
        if (!Features.isInitialized(MOD_ID)) return failures;

        for (String path : ENTITIES) checkEntity(path, failures);
        Set<Integer> itemIds = new HashSet<>();
        Item pearl = ItemRegistry.INSTANCE.get(Identifier.of(MOD_ID + ":ender_pearl"));
        checkItem("ender_pearl", pearl, itemIds, failures);
        if (pearl != null && pearl.getMaxCount() != 16) failures.add(MOD_ID + ":ender_pearl stacks to " + pearl.getMaxCount());

        checkInfested("infested_stone", Block.STONE, itemIds, failures);
        checkInfested("infested_cobblestone", Block.COBBLESTONE, itemIds, failures);
        if (Features.isEnabled(BLOCKS_MOD_ID)) {
            checkOptionalInfested("stone_bricks", itemIds, failures);
            checkOptionalInfested("mossy_stone_bricks", itemIds, failures);
            checkOptionalInfested("cracked_stone_bricks", itemIds, failures);
            checkOptionalInfested("chiseled_stone_bricks", itemIds, failures);
        }
        return failures;
    }

    private static void checkEntity(String path, List<String> failures) {
        String expectedId = MOD_ID + ":" + path;
        Entity entity = EntityRegistry.create(expectedId, null);
        if (entity == null) {
            failures.add("EntityRegistry did not create " + expectedId);
            return;
        }
        String actualId = EntityRegistry.getId(entity);
        if (!expectedId.equals(actualId)) failures.add(expectedId + " resolved back to " + actualId);
    }

    private static void checkInfested(String path, Block expectedHost, Set<Integer> itemIds, List<String> failures) {
        Identifier id = Identifier.of(MOD_ID + ":" + path);
        Block block = BlockRegistry.INSTANCE.get(id);
        if (!(block instanceof InfestedBlock infested)) {
            failures.add("BlockRegistry did not resolve infested block " + id);
            return;
        }
        if (block.id < 256) failures.add(id + " took vanilla block id " + block.id);
        if (block.id < 0 || block.id >= Block.BLOCKS.length || Block.BLOCKS[block.id] != block) {
            failures.add(id + " is not available through Block.BLOCKS at " + block.id);
        }
        if (infested.host() != expectedHost) failures.add(id + " does not preserve host " + expectedHost);
        checkItem(path, ItemRegistry.INSTANCE.get(id), itemIds, failures);
    }

    private static void checkOptionalInfested(String hostPath, Set<Integer> itemIds, List<String> failures) {
        Identifier hostId = Identifier.of(BLOCKS_MOD_ID + ":" + hostPath);
        Block host = BlockRegistry.INSTANCE.get(hostId);
        if (host == null) {
            failures.add(BLOCKS_MOD_ID + " did not register host " + hostId);
            return;
        }
        checkInfested("infested_" + hostPath, host, itemIds, failures);
    }

    private static void checkItem(String path, Item item, Set<Integer> ids, List<String> failures) {
        String identifier = MOD_ID + ":" + path;
        if (item == null) {
            failures.add("ItemRegistry did not resolve " + identifier);
            return;
        }
        if (item.id <= 1023) failures.add(identifier + " took vanilla item id " + item.id);
        if (!ids.add(item.id)) failures.add(identifier + " shares item id " + item.id);
    }
}
