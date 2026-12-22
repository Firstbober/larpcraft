package com.firstbober.larpcraft.core;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A player taking damage, around the health change in {@code PlayerEntity#damage}.
 *
 * <p>A {@link Guard} may veto the damage before it applies. A listener is told afterwards whether the
 * player's health actually fell, which is the only fact a reaction can rely on.
 */
public final class PlayerDamage {
    /** Decides whether a damage may apply to the player. */
    @FunctionalInterface
    public interface Guard {
        boolean allow(PlayerEntity player, Entity source, int amount);
    }

    /**
     * @param healthBefore the player's health before the damage call
     */
    public record Hit(PlayerEntity player, Entity source, int amount, int healthBefore) {
        /** Whether the call lowered the player's health. */
        public boolean applied() {
            return player.health < healthBefore;
        }
    }

    private static final List<Guard> GUARDS = new CopyOnWriteArrayList<>();

    private static final List<Consumer<Hit>> LISTENERS = new CopyOnWriteArrayList<>();

    private PlayerDamage() {
    }

    /** Registers a guard; call from a static initializer, before any world loads. */
    public static void guard(Guard guard) {
        GUARDS.add(guard);
    }

    /** Registers a listener; call from a static initializer, before any world loads. */
    public static void listen(Consumer<Hit> listener) {
        LISTENERS.add(listener);
    }

    /** Core mixin hook: false cancels the damage. */
    public static boolean allowed(PlayerEntity player, Entity source, int amount) {
        for (Guard guard : GUARDS) {
            if (!guard.allow(player, source, amount)) return false;
        }
        return true;
    }

    /** Core mixin hook: the damage call returned. */
    public static void post(PlayerEntity player, Entity source, int amount, int healthBefore) {
        Hit hit = new Hit(player, source, amount, healthBefore);
        for (Consumer<Hit> listener : LISTENERS) {
            listener.accept(hit);
        }
    }
}
