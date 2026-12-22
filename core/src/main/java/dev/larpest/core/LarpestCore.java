package dev.larpest.core;

import dev.larpest.core.data.AttachmentType;
import dev.larpest.core.data.PlayerData;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LarpestCore {
    public static final String MOD_ID = "larpest";
    public static final Logger LOGGER = LogManager.getLogger("larpest|core");

    static {
        // Core's attachment types, before any player data is read.
        PlayerData.register(Abilities.TYPE);
    }

    // StationAPI only registers non-public listeners behind a registered MethodHandles lookup; public needs none.
    @EventListener
    public static void init(InitEvent event) {
        Features.markInitialized(MOD_ID);
    }
}
