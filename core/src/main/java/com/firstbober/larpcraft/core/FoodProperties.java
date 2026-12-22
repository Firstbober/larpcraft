package com.firstbober.larpcraft.core;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Food values of an item as 26.4.1's {@code FoodProperties} defines them.
 *
 * @param nutrition food points gained when eaten
 * @param saturation saturation points gained when eaten (26.4.1: nutrition × modifier × 2)
 * @param meat the legacy meat flag, kept for mods that display it; hunger arithmetic does not use it
 * @param alwaysEdible whether the item can be eaten at full food
 */
public record FoodProperties(int nutrition, float saturation, boolean meat, boolean alwaysEdible) {
    private static final Map<Integer, FoodProperties> BY_ITEM_ID = new HashMap<>();

    /** Registers the values of an item; a later registration replaces an earlier one. */
    public static void register(Item item, FoodProperties properties) {
        BY_ITEM_ID.put(item.id, properties);
    }

    /** The stack's food values, or null for a non-food item or an empty hand. */
    public static FoodProperties get(ItemStack stack) {
        return stack == null ? null : BY_ITEM_ID.get(stack.itemId);
    }
}
