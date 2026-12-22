package dev.larpest.core;

import dev.larpest.core.data.AttachmentType;
import dev.larpest.core.data.PlayerData;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Set;

public class LarpestCore {
    public static final String MOD_ID = "larpest";
    public static final Logger LOGGER = LogManager.getLogger("larpest|core");

    static {
        // Core's attachment types, before any player data is read.
        PlayerData.register(Abilities.TYPE);
    }

    // This event runs after config loading, so the warning still reflects the captured startup toggles.
    @EventListener
    public static void logDisabledModules(PacketRegisterEvent event) {
        Set<String> disabled = Features.disabled();
        if (!disabled.isEmpty()) LOGGER.warn("Installed but turned off in their configs: {}", disabled);
    }

    @EventListener
    public static void init(InitEvent event) {
        Features.markInitialized(MOD_ID);
    }
}
