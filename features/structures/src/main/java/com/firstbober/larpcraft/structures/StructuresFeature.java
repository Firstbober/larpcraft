package com.firstbober.larpcraft.structures;

import com.firstbober.larpcraft.core.Features;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.world.gen.WorldGenEvent;
import net.mine_diver.unsafeevents.listener.EventListener;

/**
 * Larpcraft Beta 1.8 Structures: abandoned mineshafts and villages, written after vanilla decoration of a chunk.
 * The jar registers nothing of its own; every block is resolved at runtime, the two Beta 1.8 ones from
 * {@code larpcraft-blocks}, without which the whole feature is absent.
 */
public final class StructuresFeature {
    public StructuresFeature() {
        Features.registerToggle(Structures.MOD_ID, StructuresConfig::enabled);
    }

    @EventListener
    public static void init(InitEvent event) {
        if (!StructuresConfig.enabled()) return;
        Features.markInitialized(Structures.MOD_ID);
    }

    /** The only injection point: one event per decorated chunk on the singleplayer client and the dedicated server. */
    @EventListener
    public static void decorate(WorldGenEvent.ChunkDecoration event) {
        if (!StructuresConfig.enabled()) return;
        Structures.decorate(event);
    }
}
