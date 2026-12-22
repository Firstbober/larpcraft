package com.firstbober.larpcraft.creative.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.Set;

/**
 * Immutable creative item templates built once from the registries. Blocks and items are enumerated by
 * identifier, not by numeric ID: StationAPI assigns registered content IDs beyond Beta's fixed ranges, so a
 * range would hide every modded block and item.
 */
@Environment(EnvType.CLIENT)
public final class CreativeCatalog {
    /** Declared before the lists: {@link #buildBlocks} reads it during class initialisation. */
    private static final Set<Block> TECHNICAL_BLOCKS = Set.of(
        Block.FLOWING_WATER, Block.WATER, Block.FLOWING_LAVA, Block.LAVA,
        Block.PISTON_HEAD, Block.MOVING_PISTON, Block.FIRE, Block.NETHER_PORTAL);

    private static final List<ItemStack> BLOCKS = buildBlocks();
    private static final List<ItemStack> ITEMS = buildItems();
    private static final List<ItemStack> ALL = combine();

    private CreativeCatalog() {
    }

    public static List<ItemStack> blocks() {
        return BLOCKS;
    }

    public static List<ItemStack> items() {
        return ITEMS;
    }

    public static List<ItemStack> all() {
        return ALL;
    }

    /** Search only when the query changes; Beta has names and translation keys, but no item tags. */
    public static List<ItemStack> search(String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) return ALL;

        TranslationStorage translations = TranslationStorage.getInstance();
        List<ItemStack> matches = new ArrayList<>();
        for (ItemStack stack : ALL) {
            String translated = translations.getClientTranslation(stack.getTranslationKey());
            String key = stack.getTranslationKey().toLowerCase(Locale.ROOT);
            if ((translated != null && translated.toLowerCase(Locale.ROOT).contains(needle)) || key.contains(needle)) {
                matches.add(stack);
            }
        }
        return Collections.unmodifiableList(matches);
    }

    private static List<ItemStack> buildBlocks() {
        List<ItemStack> blocks = new ArrayList<>();
        // Vanilla first, in ID order, so the catalog keeps its familiar layout; then registered content.
        for (int id = 1; id <= 255 && id < Block.BLOCKS.length; id++) {
            Block block = Block.BLOCKS[id];
            if (block != null && !isTechnicalBlock(block)) blocks.add(new ItemStack(block, 1));
        }
        for (Identifier id : BlockRegistry.INSTANCE.getIds()) {
            Block block = BlockRegistry.INSTANCE.get(id);
            if (block == null || block.id <= 255 || isTechnicalBlock(block)) continue;
            Item item = block.asItem();
            // A block shown through a separately registered item, such as a stem shown as its seeds, is listed with the items.
            if (item == null || item instanceof BlockItem) blocks.add(new ItemStack(block, 1));
        }
        return Collections.unmodifiableList(blocks);
    }

    private static List<ItemStack> buildItems() {
        List<ItemStack> items = new ArrayList<>();
        for (Identifier id : ItemRegistry.INSTANCE.getIds()) {
            Item item = ItemRegistry.INSTANCE.get(id);
            if (item != null && item.id >= 256 && !(item instanceof BlockItem)) items.add(new ItemStack(item, 1));
        }
        return Collections.unmodifiableList(items);
    }

    private static List<ItemStack> combine() {
        List<ItemStack> all = new ArrayList<>(BLOCKS.size() + ITEMS.size());
        all.addAll(BLOCKS);
        all.addAll(ITEMS);
        return Collections.unmodifiableList(all);
    }

    private static boolean isTechnicalBlock(Block block) {
        return TECHNICAL_BLOCKS.contains(block);
    }
}
