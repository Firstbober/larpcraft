package com.firstbober.larpcraft.structures.world;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.structures.gen.LootStack;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

/** Loot stacks as Beta item stacks; melon seeds are the item {@code larpcraft-food} registers, when it is enabled. */
final class BetaLoot {
    static final String MELON_SEEDS_ID = "larpcraft-food:melon_seeds";

    private BetaLoot() {
    }

    static boolean melonSeeds() {
        return Features.isEnabled("larpcraft-food") && ItemRegistry.INSTANCE.get(Identifier.of(MELON_SEEDS_ID)) != null;
    }

    /** The stack, or {@code null} when its item does not exist in this install. */
    static ItemStack stack(LootStack stack) {
        int count = stack.count();
        return switch (stack.kind()) {
            case GOLDEN_APPLE -> new ItemStack(Item.GOLDEN_APPLE, count);
            case IRON_PICKAXE -> new ItemStack(Item.IRON_PICKAXE, count);
            case IRON_INGOT -> new ItemStack(Item.IRON_INGOT, count);
            case GOLD_INGOT -> new ItemStack(Item.GOLD_INGOT, count);
            case REDSTONE -> new ItemStack(Item.REDSTONE, count);
            case LAPIS -> new ItemStack(Item.DYE, count, 4);
            case DIAMOND -> new ItemStack(Item.DIAMOND, count);
            case COAL -> new ItemStack(Item.COAL, count);
            case BREAD -> new ItemStack(Item.BREAD, count);
            case MELON_SEEDS -> {
                Item seeds = ItemRegistry.INSTANCE.get(Identifier.of(MELON_SEEDS_ID));
                yield seeds == null ? null : new ItemStack(seeds, count);
            }
            case RAIL -> new ItemStack(Block.RAIL, count);
            case POWERED_RAIL -> new ItemStack(Block.POWERED_RAIL, count);
            case DETECTOR_RAIL -> new ItemStack(Block.DETECTOR_RAIL, count);
            case TORCH -> new ItemStack(Block.TORCH, count);
            case APPLE -> new ItemStack(Item.APPLE, count);
            case IRON_SWORD -> new ItemStack(Item.IRON_SWORD, count);
            case IRON_CHESTPLATE -> new ItemStack(Item.IRON_CHESTPLATE, count);
            case IRON_HELMET -> new ItemStack(Item.IRON_HELMET, count);
            case IRON_LEGGINGS -> new ItemStack(Item.IRON_LEGGINGS, count);
            case IRON_BOOTS -> new ItemStack(Item.IRON_BOOTS, count);
            case OBSIDIAN -> new ItemStack(Block.OBSIDIAN, count);
            case SAPLING -> new ItemStack(Block.SAPLING, count);
            case SADDLE -> new ItemStack(Item.SADDLE, count);
        };
    }
}
