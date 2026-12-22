package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.core.FoodProperties;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.hunger.Eating;
import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.hunger.client.HungerClient;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Eating one food with {@code larpcraft-hunger}, from food 18 and saturation 5: the client's right-click path
 * ({@code ItemStack#use}) starts the timed use, the hand animation and use counter run, the table values
 * land after {@code eatTicks} with exactly one item consumed, and the same food is refused at food 20.
 * Every reference to the hunger jar lives in this class, which the driver only loads when that jar is present.
 */
final class FoodEatingChecks {
    private static final int STACK = 3;
    private static final int FOOD_BEFORE = 18;
    private static final float SATURATION_BEFORE = 5.0F;
    private static final int FULL = 20;
    private static final float TOLERANCE = 0.01F;

    private static String name;
    private static ItemStack stack;
    private static int nutrition;
    private static float saturation;
    private static int eatTicks;
    private static boolean animated;

    private FoodEatingChecks() {
    }

    static FOODGameplaySmoke.Check eat(Item food) {
        return new FOODGameplaySmoke.Check("eat:" + shortName(food), (client, player) -> begin(player, food),
            (client, player, tick) -> verify(player, tick - 1));
    }

    private static String shortName(Item food) {
        String key = food.getTranslationKey();
        return key.substring(key.lastIndexOf('.') + 1);
    }

    private static void begin(ClientPlayerEntity player, Item food) {
        name = shortName(food);
        HungerState state = HungerState.get(player);
        state.food = FOOD_BEFORE;
        state.saturation = SATURATION_BEFORE;
        state.exhaustion = 0.0F;
        state.tickTimer = 0;
        // Full health: no regeneration tick moves the state while the use runs.
        player.health = 20;
        FoodProperties properties = FoodProperties.get(new ItemStack(food, 1));
        if (properties == null) {
            FOODGameplaySmoke.fail(name + ": the item is not registered as food");
            return;
        }
        nutrition = properties.nutrition();
        saturation = properties.saturation();
        eatTicks = HungerConfig.settings().eatTicks();
        FOODGameplaySmoke.metric("configuredEatTicks", eatTicks);
        stack = new ItemStack(food, STACK);
        player.inventory.main[player.inventory.selectedSlot] = stack;
        // The held use stays down for the whole bite: releasing it cancels an eat in progress.
        HungerClient.syntheticUseHeld = true;
        ItemStack result = stack.use(player.world, player);
        boolean begun = result == stack && Eating.isEating(player);
        FOODGameplaySmoke.metric(name + "Began", begun);
        if (!begun) FOODGameplaySmoke.fail(name + ": right-clicking it at food " + FOOD_BEFORE + " did not start eating");
    }

    private static boolean verify(ClientPlayerEntity player, int elapsed) {
        HungerState state = HungerState.get(player);
        int hand = player.inventory.selectedSlot;
        if (elapsed == eatTicks / 2) {
            animated = HungerClient.isLocalPlayerEating(player) && PlayerDataTracker.getUseTicks(player) > 0 && Eating.isEating(player);
        }
        if (elapsed == eatTicks - 1) {
            boolean unchanged = state.food == FOOD_BEFORE && close(state.saturation, SATURATION_BEFORE)
                && stack.count == STACK && Eating.isEating(player);
            if (!unchanged) {
                FOODGameplaySmoke.fail(name + ": the state changed one tick before eatTicks: food=" + state.food
                    + " saturation=" + state.saturation + " hand=" + stack.count);
            }
        }
        if (elapsed < eatTicks) return false;

        int expectedFood = Math.min(FULL, FOOD_BEFORE + nutrition);
        float expectedSaturation = Math.min(expectedFood, SATURATION_BEFORE + saturation);
        boolean completed = state.food == expectedFood && close(state.saturation, expectedSaturation)
            && stack.count == STACK - 1 && player.inventory.main[hand] == stack && !Eating.isEating(player);
        if (!completed) {
            FOODGameplaySmoke.fail(name + ": after " + eatTicks + " ticks food=" + state.food + " saturation=" + state.saturation
                + " hand=" + stack.count + ", expected " + expectedFood + " / " + expectedSaturation + " / " + (STACK - 1));
        }
        if (!animated) FOODGameplaySmoke.fail(name + ": the eat animation and use counter did not run during the use");

        // At full food the same bite is refused: nothing is consumed and the state stays.
        HungerClient.syntheticUseHeld = false;
        Eating.cancel(player);
        state.food = FULL;
        state.saturation = SATURATION_BEFORE;
        ItemStack second = new ItemStack(stack.itemId, 1, 0);
        player.inventory.main[hand] = second;
        ItemStack result = second.use(player.world, player);
        boolean refused = result == second && second.count == 1 && !Eating.isEating(player)
            && state.food == FULL && close(state.saturation, SATURATION_BEFORE);
        player.inventory.main[hand] = null;
        if (!refused) FOODGameplaySmoke.fail(name + ": eating was not refused at food " + FULL);

        FOODGameplaySmoke.metric(name + "Food", state.food);
        FOODGameplaySmoke.metric(name + "Saturation", state.saturation);
        FOODGameplaySmoke.metric(name + "Animated", animated);
        FOODGameplaySmoke.metric(name + "RefusedAtFull", refused);
        FOODGameplaySmoke.metric(name + "EatTicks", eatTicks);
        return true;
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) < TOLERANCE;
    }
}
