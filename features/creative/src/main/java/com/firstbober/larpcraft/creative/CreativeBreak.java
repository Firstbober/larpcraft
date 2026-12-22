package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import net.minecraft.entity.player.PlayerEntity;

/** Shared instant-break permission; the ability state is authoritative on servers and in singleplayer. */
public final class CreativeBreak {
    private CreativeBreak() {
    }

    public static boolean canBreakInstantly(PlayerEntity player) {
        return Abilities.get(player).instabuild();
    }
}
