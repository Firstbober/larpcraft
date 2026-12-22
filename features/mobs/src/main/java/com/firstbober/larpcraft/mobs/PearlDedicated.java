package com.firstbober.larpcraft.mobs;

import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;

/**
 * Dedicated-server half of the ender pearl's teleport. Its installed callback stays inert while the
 * {@code Feature → Enabled} toggle is off. It is loaded only through the
 * {@code stationapi:event_bus_server} entrypoint: the loader refuses {@code ServerPlayerEntity} and its
 * network handler on a client, and the verifier loads them as soon as a cast or an {@code instanceof} is
 * checked. A client moves the local player directly instead.
 */
public final class PearlDedicated {
    static {
        EnderPearlEntity.dedicatedTeleport = PearlDedicated::teleport;
    }

    public PearlDedicated() {
    }

    /** The vanilla teleport the {@code /tp} command uses: position set on the server, confirmed by the client. */
    private static void teleport(PlayerEntity player, double x, double y, double z) {
        if (!MobsConfig.enabled()) return;
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
        serverPlayer.velocityX = 0.0;
        serverPlayer.velocityY = 0.0;
        serverPlayer.velocityZ = 0.0;
        serverPlayer.networkHandler.teleport(x, y, z, serverPlayer.yaw, serverPlayer.pitch);
    }
}
