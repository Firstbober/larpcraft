package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.GameMode;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Game modes on the authority: a dedicated server, or the client's own world in singleplayer. The client of
 * a remote world only mirrors what {@link CreativePackets} brings it.
 */
public final class GameModes {
    /** True once the server-only entrypoint owns landing through applied movement packets. */
    private static boolean dedicated;

    private GameModes() {
    }

    /** Marks the dedicated server: its players' ticks see stale position state, so landing is not ticked. */
    public static void useDedicatedMovement() {
        dedicated = true;
    }

    /** Whether a dedicated server owns landing; a client's own world ticks it instead. */
    public static boolean dedicated() {
        return dedicated;
    }

    public static GameMode get(PlayerEntity player) {
        return Abilities.get(player).gameMode();
    }

    /** Switches a player's mode, applies the mode's abilities and tells the owner's client. */
    public static void set(PlayerEntity player, GameMode mode) {
        CreativeRules.abilities(mode, Abilities.get(player));
        CreativePackets.sync(player);
    }

    /** A player's own world starts a player without saved abilities in the world's default mode. */
    public static void applyDefault(PlayerEntity player) {
        CreativeRules.abilities(WorldDefaults.get(player.world), Abilities.get(player));
    }

    /**
     * A client's flight request. Flight only moves between the two states the player's abilities allow:
     * a player who may not fly keeps not flying.
     */
    public static boolean toggleFlight(PlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (!abilities.mayFly() || !player.isAlive()) {
            // Correct a client that predicted the toggle it was not allowed to make.
            CreativePackets.sync(player);
            return false;
        }
        abilities.setFlying(!abilities.flying());
        CreativePackets.sync(player);
        return true;
    }

    /** Authority tick for a world that moves its own player: landing ends creative flight. */
    public static void tick(PlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (abilities.flying() && player.onGround) {
            abilities.setFlying(false);
            CreativePackets.sync(player);
        }
    }
}
