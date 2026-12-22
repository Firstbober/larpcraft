package dev.larpest.creative.client;

import dev.larpest.core.Abilities;
import net.minecraft.entity.player.ClientPlayerEntity;

/** HUD predicates that depend on the local player's synchronized abilities. */
public final class CreativeHud {
    private CreativeHud() {
    }

    public static boolean hidesHealth(ClientPlayerEntity player) {
        return player != null && Abilities.get(player).invulnerable();
    }
}
