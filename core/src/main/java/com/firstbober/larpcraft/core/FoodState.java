package com.firstbober.larpcraft.core;

import net.minecraft.entity.player.PlayerEntity;

/**
 * The player's food state as far as other features need it: read the food level, charge exhaustion.
 *
 * <p>{@code larpcraft-hunger} installs the provider. Without that jar, or with it turned off, there is no food
 * state: the level reads as {@link #NO_FOOD} and {@link #addExhaustion} is a no-op. Callers must be on the
 * authoritative side ({@code !world.isRemote}): in singleplayer that is the client's own world, on a dedicated
 * server the server.
 */
public final class FoodState {
    /** Food level reported when no hunger system is installed. */
    public static final int NO_FOOD = -1;

    /** Installed once by the jar that owns food state. */
    public interface Provider {
        int foodLevel(PlayerEntity player);

        void addExhaustion(PlayerEntity player, float amount);
    }

    private static Provider provider;

    private FoodState() {
    }

    public static void install(Provider value) {
        if (provider != null) {
            throw new IllegalStateException("Food state provider is already installed");
        }
        provider = value;
    }

    /** Whether a hunger system is present. */
    public static boolean isInstalled() {
        return provider != null;
    }

    /** The player's food level, or {@link #NO_FOOD} without a hunger system. */
    public static int foodLevel(PlayerEntity player) {
        Provider current = provider;
        return current == null ? NO_FOOD : current.foodLevel(player);
    }

    /** Charges exhaustion to the player's food state, when a hunger system is installed. */
    public static void addExhaustion(PlayerEntity player, float amount) {
        Provider current = provider;
        if (current != null && amount != 0.0F) {
            current.addExhaustion(player, amount);
        }
    }
}
