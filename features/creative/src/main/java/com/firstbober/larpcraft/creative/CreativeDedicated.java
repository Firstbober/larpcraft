package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.ServerMovement;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.Packet;

/**
 * Dedicated-server code of Larpcraft Creative. It is loaded only through the
 * {@code stationapi:event_bus_server} entrypoint: the loader refuses {@code ServerPlayerEntity} on a client.
 */
public final class CreativeDedicated {
    static {
        CreativePackets.sender = CreativeDedicated::send;
        GameModes.useDedicatedMovement();
        ServerMovement.listen(CreativeDedicated::onMovement);
    }

    public CreativeDedicated() {
    }

    private static void send(PlayerEntity player, Packet packet) {
        if (!CreativeConfig.enabled()) return;
        ((ServerPlayerEntity) player).networkHandler.sendPacket(packet);
    }

    /**
     * Landing ends flight on the applied movement step. A dedicated server never moves its players itself, and
     * {@code playerTick} runs before the position packet is applied, so a landing check inside the tick would
     * read the previous packet's ground state and end flight one packet late.
     */
    private static void onMovement(ServerMovement.Step step) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = step.player();
        if (Abilities.get(player).flying() && player.onGround) GameModes.tick(player);
    }
}
