package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.PlayerDamage;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Common entrypoint of Larpcraft Creative. */
public final class CreativeFeature {
    public static final String MOD_ID = "larpcraft-creative";
    public static final Logger LOGGER = LogManager.getLogger("larpcraft|creative");

    static {
        // A creative player ignores damage, except in the void below the world, where 26.4.1 lets anyone die.
        PlayerDamage.guard((player, source, amount) -> {
            if (!CreativeConfig.enabled()) return true;
            return player.y < -64.0 || !Abilities.get(player).invulnerable();
        });
    }

    public CreativeFeature() {
        Features.registerToggle(MOD_ID, CreativeConfig::enabled);
    }

    /** Packets register after the configs are read in every mod order; InitEvent does not, so commands join here. */
    @EventListener
    public static void registerPackets(PacketRegisterEvent event) {
        if (!CreativeConfig.enabled()) return;
        CreativePackets.register(event);
        GameModeCommands.register();
    }

    @EventListener
    public static void init(InitEvent event) {
        if (!CreativeConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }
}
