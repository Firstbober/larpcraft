package com.firstbober.larpcraft.sprint;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.FoodState;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Sprint rules for both sides: a transition reported by a client, and the cost of movement that just
 * happened on the authoritative side. The authoritative side is the client's own world in singleplayer and
 * the server on a dedicated server; nothing here predicts.
 */
public final class SprintLogic {
    private SprintLogic() {
    }

    public static boolean canSprint(PlayerEntity player) {
        if (!player.isAlive() || player.isSleeping() || player.isSneaking() || player.vehicle != null) return false;
        int food = FoodState.foodLevel(player);
        return food == FoodState.NO_FOOD || SprintRules.hasSprintFood(food, Abilities.get(player).mayFly(), SprintConfig.minFoodToSprint());
    }

    /** Reject starts that violate server-known state. On-foot forward input is only known to the client. */
    static void setSprinting(PlayerEntity player, boolean requested) {
        if (player.world.isRemote) return;
        if (requested && !canSprint(player)) {
            // Mark the byte dirty even when already stopped, to correct the owner's predicted start.
            PlayerDataTracker.setSprinting(player, true);
            PlayerDataTracker.setSprinting(player, false);
        } else {
            PlayerDataTracker.setSprinting(player, requested);
        }
    }

    public static boolean canCharge(PlayerEntity player) {
        if (!FoodState.isInstalled() || !PlayerDataTracker.isSprinting(player) || !player.isAlive() || player.vehicle != null) return false;
        Abilities abilities = Abilities.get(player);
        return !abilities.invulnerable() && !abilities.flying() && !player.isOnLadder()
            && !player.isSubmergedInWater() && !player.isInFluid(Material.WATER) && !player.isTouchingLava();
    }

    public static void chargeDistance(PlayerEntity player, double dx, double dz) {
        float rate = SprintConfig.sprintExhaustion();
        if (rate != 0 && player.onGround && canCharge(player)) {
            FoodState.addExhaustion(player, SprintRules.distanceExhaustion(SprintRules.centimetres(dx, dz), rate));
        }
    }

    public static void chargeJump(PlayerEntity player) {
        if (canCharge(player)) {
            FoodState.addExhaustion(player, SprintConfig.sprintJumpExhaustion());
        }
    }
}
