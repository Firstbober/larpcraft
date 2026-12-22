package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.GameMode;

import java.util.Locale;

/** Pure game-mode rules of 26.4.1, with no dependency on the game. */
public final class CreativeRules {
    /** 26.4.1 {@code Player#DEFAULT_BLOCK_INTERACTION_RANGE} plus the creative modifier: 4.5 + 0.5. */
    public static final double CREATIVE_REACH = 5.0;

    /** 26.4.1 {@code LocalPlayer#aiStep}: a second jump press within this many ticks toggles flight. */
    public static final int FLIGHT_TOGGLE_WINDOW = 7;

    /** Vertical input of creative flight: the default flying speed 0.05 times 3.0. */
    public static final float FLIGHT_VERTICAL_INPUT = 0.15F;

    private CreativeRules() {
    }

    /**
     * The abilities of a mode (26.4.1 {@code GameType#updatePlayerAbilities}): creative may fly, builds
     * instantly and is invulnerable; both may build, and neither switch starts a flight.
     */
    public static void abilities(GameMode mode, Abilities abilities) {
        boolean creative = mode == GameMode.CREATIVE;
        abilities.setGameMode(mode);
        abilities.setMayFly(creative);
        abilities.setInstabuild(creative);
        abilities.setInvulnerable(creative);
        abilities.setFlying(false);
        abilities.setMayBuild(true);
    }

    /**
     * The mode named by a command argument: {@code survival}, {@code creative}, their short forms
     * {@code s} and {@code c}, and the 26.4.1 ids {@code 0} and {@code 1}, in any case. Adventure and
     * spectator exist in 26.4.1 but not in Larpcraft, so they and unknown names give null.
     */
    public static GameMode parse(String name) {
        if (name == null) return null;
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "survival", "s", "0" -> GameMode.SURVIVAL;
            case "creative", "c", "1" -> GameMode.CREATIVE;
            default -> null;
        };
    }
}
