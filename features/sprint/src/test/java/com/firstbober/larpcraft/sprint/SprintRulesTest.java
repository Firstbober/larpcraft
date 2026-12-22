package com.firstbober.larpcraft.sprint;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SprintRulesTest {
    private static final float EPSILON = 1.0E-6F;

    @Test
    void foodGateIsStrictlyAboveTheConfiguredThreshold() {
        assertTrue(SprintRules.hasSprintFood(7, false, 6));
        assertFalse(SprintRules.hasSprintFood(6, false, 6));

        assertTrue(SprintRules.hasSprintFood(-1, false, 20), "without hunger, even the strictest setting is inert");
        assertTrue(SprintRules.hasSprintFood(0, false, 0), "zero disables the food gate");
        assertTrue(SprintRules.hasSprintFood(1, false, 0));
        assertFalse(SprintRules.hasSprintFood(3, false, 3));
        assertTrue(SprintRules.hasSprintFood(4, false, 3));
    }

    @Test
    void flyingPlayersSprintAtAnyFoodLevel() {
        assertTrue(SprintRules.hasSprintFood(0, true, 6));
        assertTrue(SprintRules.hasSprintFood(0, true, 20));
    }

    @Test
    void sprintDistanceCostsItsRatePerMetre() {
        assertEquals(1000, SprintRules.centimetres(10.0, 0.0));
        assertEquals(1.0F, SprintRules.distanceExhaustion(1000, 0.1F), EPSILON);
        assertEquals(5.0F, SprintRules.distanceExhaustion(1000, 0.5F), EPSILON);
        assertEquals(0.0F, SprintRules.distanceExhaustion(1000, 0.0F), EPSILON);
    }

    @Test
    void distanceIsRoundedToWholeCentimetres() {
        assertEquals(0, SprintRules.centimetres(0.004, 0.0));
        assertEquals(1, SprintRules.centimetres(0.005, 0.0));
        assertEquals(500, SprintRules.centimetres(3.0, 4.0));
    }

    @Test
    void onlyARiseFromTheGroundIsAJump() {
        assertTrue(SprintRules.isGroundJump(true, 0.42));
        assertFalse(SprintRules.isGroundJump(false, 0.42), "already airborne");
        assertFalse(SprintRules.isGroundJump(true, 0.0), "no rise");
        assertFalse(SprintRules.isGroundJump(true, 1.0), "too high for a jump");
        assertFalse(SprintRules.isGroundJump(true, -0.1), "falling");
    }

    @Test
    void headOnCollisionEndsSprintAndShallowSlideDoesNot() {
        assertFalse(SprintRules.isCollisionMinor(0.0, 1.0, 0.0, 0.0), "stopped by a wall");
        assertFalse(SprintRules.isCollisionMinor(1.0, 1.0, 0.0, 1.0), "45 degrees off");
        assertTrue(SprintRules.isCollisionMinor(0.1, 1.0, 0.0, 1.0), "about 6 degrees off");
        assertTrue(SprintRules.isCollisionMinor(0.0, 1.0, 0.0, 0.3), "slowed along the wall");
    }

    @Test
    void sprintJumpPushesAlongTheFacingDirection() {
        assertEquals(0.0, SprintRules.forwardX(0.0, 0.2), 1.0E-6);
        assertEquals(0.2, SprintRules.forwardZ(0.0, 0.2), 1.0E-6);
        assertEquals(-0.2, SprintRules.forwardX(90.0, 0.2), 1.0E-6);
        assertEquals(0.0, SprintRules.forwardZ(90.0, 0.2), 1.0E-6);
        assertEquals(0.0, SprintRules.forwardX(180.0, 0.2), 1.0E-6);
        assertEquals(-0.2, SprintRules.forwardZ(180.0, 0.2), 1.0E-6);
    }

    @Test
    void wantedDirectionFollowsTheMovementConvention() {
        assertEquals(0.0, SprintRules.wantedX(0.0, 1.0, 0.0), 1.0E-6);
        assertEquals(1.0, SprintRules.wantedZ(0.0, 1.0, 0.0), 1.0E-6);
        assertEquals(1.0, SprintRules.wantedX(1.0, 0.0, 0.0), 1.0E-6);
        assertEquals(0.0, SprintRules.wantedZ(1.0, 0.0, 0.0), 1.0E-6);
    }

    @Test
    void outOfRangeNumericConfigUsesSafeEffectiveValues() {
        SprintConfig config = new SprintConfig();
        config.root.client.doubleTapWindow = -7;
        config.root.client.fovEffectScale = 2F;
        config.root.gameplay.minFoodToSprint = 21;
        config.root.gameplay.sprintExhaustion = -2F;
        config.root.gameplay.sprintJumpExhaustion = 101F;

        assertEquals(0, SprintConfig.doubleTapWindow());
        assertEquals(1F, SprintConfig.fovEffectScale());
        assertEquals(20, SprintConfig.minFoodToSprint());
        assertEquals(0F, SprintConfig.sprintExhaustion());
        assertEquals(100F, SprintConfig.sprintJumpExhaustion());
    }

    @Test
    void fovWidensByFifteenPercentScaledByTheEffectScale() {
        assertEquals(1.15F, SprintRules.fovMultiplier(true, false, 1.0F), EPSILON);
        assertEquals(1.075F, SprintRules.fovMultiplier(true, false, 0.5F), EPSILON);
        assertEquals(1.0F, SprintRules.fovMultiplier(true, true, 0.0F), EPSILON);
        assertEquals(1.0F, SprintRules.fovMultiplier(false, false, 1.0F), EPSILON);
        assertEquals(1.265F, SprintRules.fovMultiplier(true, true, 1.0F), EPSILON);
    }
}
