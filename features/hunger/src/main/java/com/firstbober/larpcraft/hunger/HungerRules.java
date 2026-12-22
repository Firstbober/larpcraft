package com.firstbober.larpcraft.hunger;

/** Pure hunger arithmetic matching 26.4.1 food ticking where Beta's integer health permits. */
public final class HungerRules {
    private HungerRules() {
    }

    /** The health and starvation outcomes for one hunger tick. */
    public record Tick(int heal, boolean starvationDamage) {
    }

    /** Advances food state once and returns the health effects for the caller to apply. */
    public static Tick tick(HungerState state, HungerSettings settings, int difficulty, int health,
                            boolean canHeal, int age) {
        if (state.exhaustion > 4.0F) {
            state.exhaustion -= 4.0F;
            if (state.saturation > 0.0F) {
                state.saturation = Math.max(state.saturation - 1.0F, 0.0F);
            } else if (difficulty != 0) {
                state.food = Math.max(state.food - 1, 0);
            }
        }

        int heal = 0;
        boolean starvationDamage = false;
        if (settings.naturalRegeneration() && settings.fastRegeneration() && state.saturation > 0.0F
            && canHeal && state.food >= settings.fastRegenMinFood()) {
            state.tickTimer++;
            if (state.tickTimer >= settings.fastRegenTicks()) {
                float saturationSpent = Math.min(state.saturation, 6.0F);
                float accumulatedHeal = state.regenCarry + saturationSpent / 6.0F;
                heal = (int) accumulatedHeal;
                state.regenCarry = accumulatedHeal - heal;
                addExhaustion(state, settings, saturationSpent);
                state.tickTimer = 0;
            }
        } else if (settings.naturalRegeneration() && state.food >= settings.regenMinFood() && canHeal) {
            state.tickTimer++;
            if (state.tickTimer >= settings.regenTicks()) {
                heal = 1;
                addExhaustion(state, settings, 6.0F);
                state.tickTimer = 0;
            }
        } else if (state.food <= 0) {
            state.tickTimer++;
            if (state.tickTimer >= settings.starvationTicks()) {
                starvationDamage = starves(settings, difficulty, health);
                state.tickTimer = 0;
            }
        } else {
            state.tickTimer = 0;
        }

        if (difficulty == 0) {
            if (age % 20 == 0 && settings.naturalRegeneration()) {
                if (canHeal) heal++;
                state.saturation = Math.min(state.saturation + 1.0F, 20.0F);
            }
            if (age % 10 == 0 && state.food < 20) {
                state.food++;
            }
        }

        return new Tick(heal, starvationDamage);
    }

    /** Adds scaled exhaustion, capped at 40 as in 26.4.1 {@code FoodData#addExhaustion}. */
    public static void addExhaustion(HungerState state, HungerSettings settings, float amount) {
        state.exhaustion = Math.min(state.exhaustion + amount * settings.exhaustionMultiplier(), 40.0F);
    }

    /** Adds food and saturation, clamping saturation to the resulting food level. */
    public static void eat(HungerState state, int nutrition, float saturation) {
        state.food = Math.max(0, Math.min(20, state.food + nutrition));
        state.saturation = Math.max(0.0F, Math.min(state.food, state.saturation + saturation));
    }

    /** Whether the food's always-edible property permits eating at a full food level. */
    public static boolean canEat(HungerState state, boolean alwaysEdible) {
        return alwaysEdible || state.food < 20;
    }

    /** Whether an elapsed starvation interval may damage a player at this difficulty and health. */
    public static boolean starves(HungerSettings settings, int difficulty, int health) {
        if (!settings.starvation()) return false;
        if (settings.starvationMinHealth() != -1) return health > settings.starvationMinHealth();
        return switch (difficulty) {
            case 1 -> health > 10;
            case 2 -> health > 1;
            case 3 -> health > 0;
            default -> false;
        };
    }
}
