package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.GameMode;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.entity.player.PlayerEvent;

/** Mode-aware reach for both block targeting and entity interaction checks, on the client and the server. */
public final class CreativeReach {
    public CreativeReach() {
    }

    @EventListener
    public static void onReach(PlayerEvent.Reach event) {
        if (!CreativeConfig.enabled()) return;
        if (GameModes.get(event.player) == GameMode.CREATIVE) {
            event.currentReach = CreativeRules.CREATIVE_REACH;
        }
    }
}
