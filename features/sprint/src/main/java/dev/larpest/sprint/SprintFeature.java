package dev.larpest.sprint;

import dev.larpest.core.Features;
import dev.larpest.core.PlayerAttack;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import net.modificationstation.stationapi.api.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Common entrypoint of Larpest Sprint: registers packets and initializes the module when enabled. */
public final class SprintFeature {
    public static final String MOD_ID = "larpest-sprint";
    public static final Logger LOGGER = LogManager.getLogger("larpest|sprint");

    static {
        PlayerAttack.listen(SprintMelee::onMeleeHit);
    }

    public SprintFeature() {
        Features.registerToggle(MOD_ID, SprintConfig::enabled);
    }

    @EventListener
    public static void registerPackets(PacketRegisterEvent event) {
        if (!SprintConfig.enabled()) return;
        event.register(Identifier.of("larpest-sprint:sprint"), SprintC2SPacket.TYPE);
    }

    @EventListener
    public static void init(InitEvent event) {
        if (!SprintConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }
}
