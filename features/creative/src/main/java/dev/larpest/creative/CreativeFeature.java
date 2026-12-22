package dev.larpest.creative;

import dev.larpest.core.Abilities;
import dev.larpest.core.Features;
import dev.larpest.core.PlayerDamage;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Common entrypoint of Larpest Creative. */
public final class CreativeFeature {
    public static final String MOD_ID = "larpest-creative";
    public static final Logger LOGGER = LogManager.getLogger("larpest|creative");

    static {
        // A creative player ignores damage, except in the void below the world, where 26.4.1 lets anyone die.
        PlayerDamage.guard((player, source, amount) -> player.y < -64.0 || !Abilities.get(player).invulnerable());
        GameModeCommands.register();
    }

    @EventListener
    public static void registerPackets(PacketRegisterEvent event) {
        CreativePackets.register(event);
    }

    @EventListener
    public static void init(InitEvent event) {
        Features.markInitialized(MOD_ID);
    }
}
