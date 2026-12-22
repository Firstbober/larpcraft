package com.firstbober.larpcraft.hunger;

import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.core.ServerMovement;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;

/**
 * Dedicated-server code of Larpcraft Hunger. It is loaded only through the {@code stationapi:event_bus_server}
 * entrypoint: the loader refuses {@code ServerPlayerEntity} and its network handler on a client, and the
 * verifier loads them as soon as a cast or an {@code instanceof} is checked.
 */
public final class HungerDedicated {
    /** A ground jump's first tick rises 0.42; anything higher is a teleport, not a jump. */
    private static final double MAX_JUMP_RISE = 0.5;

    static {
        HungerPackets.sender = HungerDedicated::send;
        ServerMovement.listen(HungerDedicated::chargeMovement);
    }

    public HungerDedicated() {
    }

    private static void send(PlayerEntity player, HungerStateS2CPacket packet) {
        if (!HungerConfig.enabled()) return;
        ((ServerPlayerEntity) player).networkHandler.sendPacket(packet);
    }

    /**
     * Charges what a dedicated server can only see through movement packets: swim distance, and the first
     * tick of a jump that is not a sprint jump (the sprint jar charges those itself).
     */
    private static void chargeMovement(ServerMovement.Step step) {
        if (!HungerConfig.enabled()) return;
        PlayerEntity player = step.player();
        HungerServer.chargeSwim(player, step.x(), step.z());
        if (!PlayerDataTracker.isSprinting(player) && step.wasOnGround()
            && step.y() > 0.0 && step.y() <= MAX_JUMP_RISE) {
            HungerServer.addExhaustion(player, 0.05F);
        }
    }
}
