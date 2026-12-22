package com.firstbober.larpcraft.sprint;

import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.core.ServerMovement;
import net.minecraft.entity.player.ServerPlayerEntity;

/**
 * Dedicated-server code of Larpcraft Sprint. It is loaded only through the {@code stationapi:event_bus_server}
 * entrypoint: the loader refuses {@code ServerPlayerEntity} on a client, and the verifier loads it as soon
 * as a cast or an {@code instanceof} is checked.
 */
public final class SprintDedicated {
    static {
        ServerMovement.listen(SprintDedicated::chargeMovement);
    }

    public SprintDedicated() {
    }

    /** Sprint cost from the position change in an accepted movement packet. */
    private static void chargeMovement(ServerMovement.Step step) {
        if (!SprintConfig.enabled()) return;
        ServerPlayerEntity player = step.player();
        if (!PlayerDataTracker.isSprinting(player)) return;
        if (!SprintLogic.canSprint(player)) {
            PlayerDataTracker.setSprinting(player, false);
            return;
        }
        if (player.onGround) {
            SprintLogic.chargeDistance(player, step.x(), step.z());
        } else if (SprintRules.isGroundJump(step.wasOnGround(), step.y())) {
            SprintLogic.chargeJump(player);
        }
    }
}
