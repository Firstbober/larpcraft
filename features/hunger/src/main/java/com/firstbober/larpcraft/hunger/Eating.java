package com.firstbober.larpcraft.hunger;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.FoodProperties;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.function.BiPredicate;

/** Server-authoritative food use, with a client callback for predicting the hand animation. */
public final class Eating {
    /** The client may predict eating only when its local food state permits it. */
    public static BiPredicate<PlayerEntity, ItemStack> clientPrediction = (player, stack) -> false;

    private Eating() {
    }

    /** Returns null for vanilla to handle non-food items; every food use cancels vanilla's instant healing. */
    public static ItemStack use(ItemStack stack, World world, PlayerEntity player) {
        if (!HungerConfig.enabled()) return null;
        if (stack == null || stack.count <= 0 || FoodProperties.get(stack) == null) return null;
        if (world.isRemote) {
            clientPrediction.test(player, stack);
        } else {
            begin(player);
        }
        return stack;
    }

    /** Starts eating the held food if allowed, or accepts an idempotent repeat for the same item. */
    public static boolean begin(PlayerEntity player) {
        if (!HungerConfig.enabled()) return false;
        if (player.dead) return false;
        PlayerInventory inventory = player.inventory;
        ItemStack stack = inventory.main[inventory.selectedSlot];
        if (stack == null || stack.count <= 0) return false;

        FoodProperties properties = FoodProperties.get(stack);
        if (properties == null) return false;
        HungerState state = HungerState.get(player);
        if (!HungerRules.canEat(state, properties.alwaysEdible())) return false;
        if (state.eatTicks > 0 && state.eatingItem == stack.itemId) return true;

        state.eatTicks = HungerConfig.settings().eatTicks();
        state.eatingItem = stack.itemId;
        PlayerDataTracker.setUseTicks(player, state.eatTicks);
        return true;
    }

    /** Stops an active use on the authority and clears the shared hand-use timer. */
    public static void cancel(PlayerEntity player) {
        if (!HungerConfig.enabled()) return;
        HungerState state = HungerState.get(player);
        state.eatTicks = 0;
        state.eatingItem = 0;
        PlayerDataTracker.setUseTicks(player, 0);
    }

    public static boolean isEating(PlayerEntity player) {
        if (!HungerConfig.enabled()) return false;
        return HungerState.get(player).eatTicks > 0;
    }

    /** Advances the authoritative use timer and consumes one item on completion, unless the player has infinite materials. */
    public static void tick(PlayerEntity player) {
        if (!HungerConfig.enabled()) return;
        HungerState state = HungerState.get(player);
        if (state.eatTicks <= 0) return;

        PlayerInventory inventory = player.inventory;
        int slot = inventory.selectedSlot;
        ItemStack stack = inventory.main[slot];
        if (player.dead || stack == null || stack.count <= 0 || stack.itemId != state.eatingItem) {
            cancel(player);
            return;
        }

        FoodProperties properties = FoodProperties.get(stack);
        if (properties == null) {
            cancel(player);
            return;
        }

        state.eatTicks--;
        PlayerDataTracker.setUseTicks(player, state.eatTicks);
        if (state.eatTicks > 0) return;

        HungerRules.eat(state, properties.nutrition(), properties.saturation());
        // A player with infinite materials keeps the item and gets no remainder.
        if (!Abilities.get(player).instabuild()) {
            stack.count--;
            if (stack.count <= 0) {
                inventory.main[slot] = stack.itemId == Item.MUSHROOM_STEW.id ? new ItemStack(Item.BOWL) : null;
            }
        }
        state.eatingItem = 0;
        PlayerDataTracker.setUseTicks(player, 0);
    }
}
