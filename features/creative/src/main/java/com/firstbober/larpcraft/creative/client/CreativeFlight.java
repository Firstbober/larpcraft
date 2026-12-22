package com.firstbober.larpcraft.creative.client;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.creative.CreativePackets;
import com.firstbober.larpcraft.creative.CreativeRules;
import com.firstbober.larpcraft.creative.GameModes;
import com.firstbober.larpcraft.creative.mixin.client.KeyboardInputAccessor;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.entity.player.ClientPlayerEntity;

/** Client input and movement for creative flight; multiplayer changes are predicted until the server responds. */
public final class CreativeFlight {
    private static ClientPlayerEntity trackedPlayer;
    private static boolean lastJumpDown;
    private static long tick;
    private static long lastJumpTick = Long.MIN_VALUE;

    private CreativeFlight() {
    }

    /** Called at the local player's movement head, before that method refreshes its current input fields. */
    public static void tick(ClientPlayerEntity player) {
        if (trackedPlayer != player) {
            trackedPlayer = player;
            lastJumpDown = false;
            tick = 0;
            lastJumpTick = Long.MIN_VALUE;
        }
        tick++;

        boolean jumpDown;
        if (player.input instanceof KeyboardInput input) {
            // KeyboardInput key slot 4 is the jump binding, updated by key events before this tick.
            jumpDown = ((KeyboardInputAccessor) (Object) input).larpcraft$keys()[4];
        } else {
            jumpDown = player.input.jumping;
        }
        if (jumpDown && !lastJumpDown) {
            boolean doubleTap = lastJumpTick != Long.MIN_VALUE
                && tick - lastJumpTick <= CreativeRules.FLIGHT_TOGGLE_WINDOW;
            lastJumpTick = tick;

            Abilities abilities = Abilities.get(player);
            if (doubleTap && !player.onGround && player.vehicle == null
                && !player.isSubmergedInWater() && !player.isTouchingLava()
                && player.isAlive() && abilities.mayFly() && !abilities.flying()) {
                if (player.world.isRemote) {
                    abilities.setFlying(true);
                    CreativePackets.sendFlightToggle();
                } else {
                    GameModes.toggleFlight(player);
                }
            }
        }
        lastJumpDown = jumpDown;

        Abilities abilities = Abilities.get(player);
        if (player.onGround && abilities.flying()) {
            if (player.world.isRemote) {
                abilities.setFlying(false);
            } else {
                GameModes.tick(player);
            }
        }
    }

    /** Adds the vertical controls before vanilla travel applies gravity and movement. */
    public static void beforeTravel(ClientPlayerEntity player) {
        if (!Abilities.get(player).flying()) return;
        if (player.input.jumping) player.velocityY += CreativeRules.FLIGHT_VERTICAL_INPUT;
        if (player.input.sneaking) player.velocityY -= CreativeRules.FLIGHT_VERTICAL_INPUT;
    }

    /** Applies the 26.4.1 creative-flight vertical damping after vanilla travel. */
    public static void afterTravel(ClientPlayerEntity player) {
        if (Abilities.get(player).flying()) player.velocityY *= 0.6D;
    }
}
