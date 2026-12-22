package com.firstbober.larpcraft.hunger;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HungerRulesTest {
    private static final float EPSILON = 1.0E-6F;

    @Test
    void defaultsMatch26_4_1() {
        assertEquals(new HungerSettings(1.0F, true, 18, 80, true, 20, 10, true, 80, -1, 32), HungerSettings.DEFAULT);
        HungerState state = new HungerState();
        assertEquals(20, state.food);
        assertEquals(5.0F, state.saturation, EPSILON);
        assertEquals(0.0F, state.exhaustion, EPSILON);
        assertEquals(0, state.tickTimer);
    }

    @Test
    void exhaustionDrainsOnlyAboveFourAndSpendsSaturationBeforeFood() {
        HungerState state = new HungerState();
        state.exhaustion = 4.0F;
        state.saturation = 3.0F;
        HungerRules.tick(state, HungerSettings.DEFAULT, 2, 20, false, 1);
        assertEquals(4.0F, state.exhaustion, EPSILON);
        assertEquals(3.0F, state.saturation, EPSILON);
        assertEquals(20, state.food);

        state.exhaustion = 4.01F;
        HungerRules.tick(state, HungerSettings.DEFAULT, 2, 20, false, 2);
        assertEquals(4.01F - 4.0F, state.exhaustion, EPSILON);
        assertEquals(2.0F, state.saturation, EPSILON);
        assertEquals(20, state.food);

        state.saturation = 0.0F;
        state.exhaustion = 4.01F;
        HungerRules.tick(state, HungerSettings.DEFAULT, 2, 20, false, 3);
        assertEquals(19, state.food);
        state.food = 20;
        state.exhaustion = 4.01F;
        HungerRules.tick(state, HungerSettings.DEFAULT, 0, 20, false, 4);
        assertEquals(20, state.food);
    }

    @Test
    void exhaustionMultiplierScalesAddsAndCapsAtForty() {
        HungerState state = new HungerState();
        HungerRules.addExhaustion(state, settings(0.5F, true, 18, 80, true, 20, 10, true, 80, -1, 32), 10.0F);
        assertEquals(5.0F, state.exhaustion, EPSILON);

        HungerRules.addExhaustion(state, settings(0.0F, true, 18, 80, true, 20, 10, true, 80, -1, 32), 10.0F);
        assertEquals(5.0F, state.exhaustion, EPSILON);

        state.exhaustion = 39.0F;
        HungerRules.addExhaustion(state, HungerSettings.DEFAULT, 10.0F);
        assertEquals(40.0F, state.exhaustion, EPSILON);
    }

    @Test
    void eatingClampsFoodAndSaturationAndHonorsAlwaysEdible() {
        HungerState state = new HungerState();
        state.food = 19;
        state.saturation = 19.5F;
        HungerRules.eat(state, 10, 5.0F);
        assertEquals(20, state.food);
        assertEquals(20.0F, state.saturation, EPSILON);
        assertFalse(HungerRules.canEat(state, false));
        assertTrue(HungerRules.canEat(state, true));

        HungerRules.eat(state, -30, -5.0F);
        assertEquals(0, state.food);
        assertEquals(0.0F, state.saturation, EPSILON);
        assertTrue(HungerRules.canEat(state, false));
    }

    @Test
    void fastRegenerationHealsAfterTenTicksAndAddsSixExhaustion() {
        HungerState state = new HungerState();
        state.food = 20;
        state.saturation = 6.0F;
        for (int i = 1; i < 10; i++) {
            assertEquals(0, HungerRules.tick(state, HungerSettings.DEFAULT, 2, 10, true, i).heal());
            assertEquals(0.0F, state.exhaustion, EPSILON);
            assertEquals(i, state.tickTimer);
        }

        HungerRules.Tick result = HungerRules.tick(state, HungerSettings.DEFAULT, 2, 10, true, 10);
        assertEquals(1, result.heal());
        assertFalse(result.starvationDamage());
        assertEquals(6.0F, state.exhaustion, EPSILON);
        assertEquals(6.0F, state.saturation, EPSILON);
        assertEquals(0, state.tickTimer);
    }

    @Test
    void ordinaryRegenerationHealsAtEighteenFoodAfterEightyTicksButNotAtSeventeen() {
        HungerState state = new HungerState();
        state.food = 18;
        state.saturation = 0.0F;
        for (int i = 1; i < 80; i++) {
            assertEquals(0, HungerRules.tick(state, HungerSettings.DEFAULT, 2, 10, true, i).heal());
        }
        assertEquals(1, HungerRules.tick(state, HungerSettings.DEFAULT, 2, 10, true, 80).heal());
        assertEquals(6.0F, state.exhaustion, EPSILON);
        assertEquals(0, state.tickTimer);

        state = new HungerState();
        state.food = 17;
        state.saturation = 0.0F;
        for (int i = 1; i <= 80; i++) {
            assertEquals(0, HungerRules.tick(state, HungerSettings.DEFAULT, 2, 10, true, i).heal());
        }
        assertEquals(0, state.tickTimer);
        assertEquals(0.0F, state.exhaustion, EPSILON);
    }

    @Test
    void ineligibleRegenerationResetsItsTimer() {
        HungerState state = new HungerState();
        state.food = 17;
        state.tickTimer = 79;
        HungerRules.tick(state, HungerSettings.DEFAULT, 2, 10, true, 1);
        assertEquals(0, state.tickTimer);

        state.food = 18;
        state.tickTimer = 25;
        HungerRules.tick(state, HungerSettings.DEFAULT, 2, 20, false, 2);
        assertEquals(0, state.tickTimer);
    }

    @Test
    void starvationUsesDifficultyFloorsAndHonorsItsSetting() {
        assertFalse(HungerRules.starves(HungerSettings.DEFAULT, 1, 10));
        assertTrue(HungerRules.starves(HungerSettings.DEFAULT, 1, 11));
        assertFalse(HungerRules.starves(HungerSettings.DEFAULT, 2, 1));
        assertTrue(HungerRules.starves(HungerSettings.DEFAULT, 2, 2));
        assertFalse(HungerRules.starves(HungerSettings.DEFAULT, 3, 0));
        assertTrue(HungerRules.starves(HungerSettings.DEFAULT, 3, 1));
        assertFalse(HungerRules.starves(HungerSettings.DEFAULT, 0, 20));

        HungerSettings healthFloor = settings(1.0F, true, 18, 80, true, 20, 10, true, 80, 10, 32);
        assertFalse(HungerRules.starves(healthFloor, 0, 10));
        assertTrue(HungerRules.starves(healthFloor, 0, 11));
        assertFalse(HungerRules.starves(healthFloor, 3, 10));
        assertTrue(HungerRules.starves(healthFloor, 3, 11));

        HungerSettings disabled = settings(1.0F, true, 18, 80, true, 20, 10, false, 80, -1, 32);
        assertFalse(HungerRules.starves(disabled, 3, 20));
    }

    @Test
    void naturalRegenerationOffStopsBothHealBranchesButNotStarvation() {
        HungerSettings settings = settings(1.0F, false, 18, 80, true, 20, 10, true, 80, -1, 32);
        HungerState state = new HungerState();
        state.food = 20;
        state.saturation = 6.0F;
        for (int i = 1; i <= 10; i++) {
            assertEquals(0, HungerRules.tick(state, settings, 2, 10, true, i).heal());
        }
        assertEquals(0, state.tickTimer);
        assertEquals(0.0F, state.exhaustion, EPSILON);

        state.food = 18;
        state.saturation = 0.0F;
        for (int i = 1; i <= 80; i++) {
            assertEquals(0, HungerRules.tick(state, settings, 2, 10, true, i).heal());
        }
        assertEquals(0, state.tickTimer);

        state.food = 0;
        state.tickTimer = 79;
        HungerRules.Tick starvation = HungerRules.tick(state, settings, 2, 2, false, 81);
        assertTrue(starvation.starvationDamage());
        assertEquals(0, state.tickTimer);
    }

    @Test
    void nonDefaultThresholdsDisableFastRegenAndSetFortyTickStarvation() {
        HungerSettings settings = settings(1.0F, true, 14, 10, false, 20, 10, true, 40, -1, 32);
        HungerState state = new HungerState();
        state.food = 14;
        state.saturation = 6.0F;
        for (int i = 1; i < 10; i++) {
            assertEquals(0, HungerRules.tick(state, settings, 2, 10, true, i).heal());
        }
        assertEquals(1, HungerRules.tick(state, settings, 2, 10, true, 10).heal());
        assertEquals(6.0F, state.exhaustion, EPSILON);
        assertEquals(6.0F, state.saturation, EPSILON);

        state = new HungerState();
        state.food = 0;
        for (int i = 1; i < 40; i++) {
            assertFalse(HungerRules.tick(state, settings, 2, 2, false, i).starvationDamage());
        }
        assertTrue(HungerRules.tick(state, settings, 2, 2, false, 40).starvationDamage());
        assertEquals(0, state.tickTimer);
    }

    @Test
    void peacefulFoodSaturationAndHealthRecoverOnTheirIntervals() {
        HungerSettings settings = settings(1.0F, true, 18, 80, false, 20, 10, true, 80, -1, 32);
        HungerState state = new HungerState();
        state.food = 19;
        state.saturation = 19.5F;
        for (int age = 1; age <= 20; age++) {
            HungerRules.Tick result = HungerRules.tick(state, settings, 0, 10, true, age);
            if (age < 20) assertEquals(0, result.heal());
            else assertEquals(1, result.heal());
            if (age == 10) assertEquals(20, state.food);
        }
        assertEquals(20, state.food);
        assertEquals(20.0F, state.saturation, EPSILON);
    }

    private static HungerSettings settings(float multiplier, boolean naturalRegeneration, int regenMinFood,
                                           int regenTicks, boolean fastRegeneration, int fastRegenMinFood,
                                           int fastRegenTicks, boolean starvation, int starvationTicks,
                                           int starvationMinHealth, int eatTicks) {
        return new HungerSettings(multiplier, naturalRegeneration, regenMinFood, regenTicks, fastRegeneration,
            fastRegenMinFood, fastRegenTicks, starvation, starvationTicks, starvationMinHealth, eatTicks);
    }
}
