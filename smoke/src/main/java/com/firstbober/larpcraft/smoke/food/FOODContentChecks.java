package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodProperties;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Registration checks for {@code larpcraft-food}: the seven items and the melon stem resolve by identifier
 * with unique numeric IDs beyond Beta's ranges, the stem owns no item of its own, and the six foods carry
 * their 26.4.1 values. Registry lookups only, so this class loads without the food jar's classes.
 */
public final class FOODContentChecks {
    private static final String MOD = "larpcraft-food";
    private static final String[] ITEMS = {
        "chicken", "cooked_chicken", "beef", "cooked_beef", "melon_slice", "melon_seeds", "rotten_flesh"};

    private FOODContentChecks() {
    }

    public static List<String> failures() {
        List<String> failures = new ArrayList<>();
        if (!Features.isInitialized(MOD)) return failures;
        Set<Integer> ids = new HashSet<>();
        for (String path : ITEMS) {
            Identifier id = Identifier.of(MOD + ":" + path);
            Item item = ItemRegistry.INSTANCE.get(id);
            if (item == null) {
                failures.add(MOD + " did not register item " + id);
                continue;
            }
            if (item.id <= 1023) failures.add(id + " took vanilla item id " + item.id);
            if (!ids.add(item.id)) failures.add(id + " shares item id " + item.id);
        }
        Identifier stemId = Identifier.of(MOD + ":melon_stem");
        Block stem = BlockRegistry.INSTANCE.get(stemId);
        if (stem == null) failures.add(MOD + " did not register block " + stemId);
        else if (stem.id < 256) failures.add(stemId + " took vanilla block id " + stem.id);
        // The stem's item is the seeds: StationAPI's automatic block item must not have made a second one.
        if (ItemRegistry.INSTANCE.get(stemId) != null) failures.add(MOD + " registered a second item " + stemId + " for the melon stem");
        failures.addAll(foodFailures("chicken", 2, 1.2F));
        failures.addAll(foodFailures("cooked_chicken", 6, 7.2F));
        failures.addAll(foodFailures("beef", 3, 1.8F));
        failures.addAll(foodFailures("cooked_beef", 8, 12.8F));
        failures.addAll(foodFailures("melon_slice", 2, 1.2F));
        failures.addAll(foodFailures("rotten_flesh", 4, 0.8F));
        return failures;
    }

    private static List<String> foodFailures(String path, int nutrition, float saturation) {
        Item item = ItemRegistry.INSTANCE.get(Identifier.of(MOD + ":" + path));
        List<String> failures = new ArrayList<>();
        if (item == null) return failures;
        FoodProperties properties = FoodProperties.get(new ItemStack(item, 1));
        if (properties == null) {
            failures.add(MOD + ":" + path + " has no food properties");
        } else if (properties.nutrition() != nutrition || Math.abs(properties.saturation() - saturation) > 1.0e-4F
            || properties.meat() || properties.alwaysEdible()) {
            failures.add(MOD + ":" + path + " has food values " + properties + " instead of " + nutrition + "/" + saturation);
        }
        if (item.getMaxCount() != 64) failures.add(MOD + ":" + path + " stacks to " + item.getMaxCount() + " instead of 64");
        return failures;
    }
}
