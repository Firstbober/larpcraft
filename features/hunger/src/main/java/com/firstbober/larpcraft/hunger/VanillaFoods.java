package com.firstbober.larpcraft.hunger;

import com.firstbober.larpcraft.core.FoodProperties;
import net.minecraft.item.Item;

/** The food values for b1.7.3's consumable items and cake slices. */
public final class VanillaFoods {
    public static final FoodProperties CAKE = new FoodProperties(2, 0.4F, false, false);

    private VanillaFoods() {
    }

    public static void register() {
        if (!HungerConfig.enabled()) return;
        FoodProperties.register(Item.APPLE, new FoodProperties(4, 2.4F, false, false));
        FoodProperties.register(Item.GOLDEN_APPLE, new FoodProperties(4, 9.6F, false, true));
        FoodProperties.register(Item.BREAD, new FoodProperties(5, 6.0F, false, false));
        FoodProperties.register(Item.RAW_PORKCHOP, new FoodProperties(3, 1.8F, true, false));
        FoodProperties.register(Item.COOKED_PORKCHOP, new FoodProperties(8, 12.8F, true, false));
        FoodProperties.register(Item.RAW_FISH, new FoodProperties(2, 0.4F, false, false));
        FoodProperties.register(Item.COOKED_FISH, new FoodProperties(5, 6.0F, false, false));
        FoodProperties.register(Item.MUSHROOM_STEW, new FoodProperties(6, 7.2F, false, false));
        FoodProperties.register(Item.COOKIE, new FoodProperties(2, 0.4F, false, false));
    }
}
