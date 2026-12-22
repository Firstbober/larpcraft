package com.firstbober.larpcraft.hunger;

import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.function.BiConsumer;

/** Registration and change detection for hunger packets. */
public final class HungerPackets {
    /**
     * Sends a state packet to a player of a dedicated server; installed by {@link HungerDedicated}. Elsewhere
     * (singleplayer reads the same state directly) it stays a no-op.
     */
    public static BiConsumer<PlayerEntity, HungerStateS2CPacket> sender = (player, packet) -> {
    };

    private HungerPackets() {
    }

    public static void register(PacketRegisterEvent event) {
        if (!HungerConfig.enabled()) return;
        event.register(Identifier.of("larpcraft-hunger:cancel_eating"), CancelEatingC2SPacket.TYPE);
        event.register(Identifier.of("larpcraft-hunger:state"), HungerStateS2CPacket.TYPE);
    }

    /** Sends only changed display state; exhaustion and timers remain on the authority. */
    public static void sync(PlayerEntity player) {
        if (!HungerConfig.enabled()) return;
        HungerState state = HungerState.get(player);
        if (state.food == state.syncedFood
            && Float.compare(state.saturation, state.syncedSaturation) == 0
            && state.starved == state.syncedStarved) return;

        sender.accept(player, new HungerStateS2CPacket(state.food, state.saturation, state.starved));
        state.syncedFood = state.food;
        state.syncedSaturation = state.saturation;
        state.syncedStarved = state.starved;
    }
}
