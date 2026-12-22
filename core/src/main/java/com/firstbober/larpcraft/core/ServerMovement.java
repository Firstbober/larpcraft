package com.firstbober.larpcraft.core;

import net.minecraft.entity.player.ServerPlayerEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Movement of a player on a dedicated server, as the server accepted it.
 *
 * <p>The server does not simulate players: it applies the position packets its clients send. Every packet
 * that passes vanilla's checks is one {@link Step}; rejected or teleported movement produces none. Features
 * listen here instead of each hooking the network handler.
 */
public final class ServerMovement {
    /**
     * @param x distance moved by the packet
     * @param y height difference; a small positive value from the ground is the first tick of a jump
     * @param z distance moved by the packet
     * @param wasOnGround whether the player stood on the ground before the packet was applied
     */
    public record Step(ServerPlayerEntity player, double x, double y, double z, boolean wasOnGround) {
    }

    private static final List<Consumer<Step>> LISTENERS = new CopyOnWriteArrayList<>();

    private ServerMovement() {
    }

    /** Registers a listener; call from a static initializer, before any player joins. */
    public static void listen(Consumer<Step> listener) {
        LISTENERS.add(listener);
    }

    /** Core mixin hook: the network handler applied one position packet. */
    public static void post(ServerPlayerEntity player, double x, double y, double z, boolean wasOnGround) {
        Step step = new Step(player, x, y, z, wasOnGround);
        for (Consumer<Step> listener : LISTENERS) {
            listener.accept(step);
        }
    }
}
