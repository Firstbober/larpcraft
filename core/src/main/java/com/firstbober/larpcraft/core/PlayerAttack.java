package com.firstbober.larpcraft.core;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A player's melee hit, around the target's damage call in {@code PlayerEntity#attack}.
 *
 * <p>b1.7.3 discards whether the damage was applied; the target moving under the blow is the evidence a
 * hit connected, which is what a sprint stop and an exhaustion charge both depend on.
 */
public final class PlayerAttack {
    /**
     * @param velocityX the target's velocity before the hit
     * @param velocityY the target's velocity before the hit
     * @param velocityZ the target's velocity before the hit
     * @param velocityXAfter the target's velocity after the hit
     * @param velocityYAfter the target's velocity after the hit
     * @param velocityZAfter the target's velocity after the hit
     */
    public record Hit(PlayerEntity player, Entity target,
                      double velocityX, double velocityY, double velocityZ,
                      double velocityXAfter, double velocityYAfter, double velocityZAfter) {
        /** Whether the blow moved the target. */
        public boolean knockedBack() {
            return velocityX != velocityXAfter || velocityY != velocityYAfter || velocityZ != velocityZAfter;
        }
    }

    private static final List<Consumer<Hit>> LISTENERS = new CopyOnWriteArrayList<>();

    private PlayerAttack() {
    }

    /** Registers a listener; call from a static initializer, before any world loads. */
    public static void listen(Consumer<Hit> listener) {
        LISTENERS.add(listener);
    }

    /** Core mixin hook: the target's damage call returned. */
    public static void post(Hit hit) {
        for (Consumer<Hit> listener : LISTENERS) {
            listener.accept(hit);
        }
    }
}
