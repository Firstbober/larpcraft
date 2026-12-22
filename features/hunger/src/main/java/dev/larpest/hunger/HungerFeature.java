package dev.larpest.hunger;

import dev.larpest.core.Features;
import dev.larpest.core.FoodState;
import dev.larpest.core.PlayerAttack;
import dev.larpest.core.PlayerDamage;
import dev.larpest.core.data.PlayerData;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import net.modificationstation.stationapi.api.event.registry.AfterBlockAndItemRegisterEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Common entrypoint of Larpest Hunger. */
public final class HungerFeature {
    public static final String MOD_ID = "larpest-hunger";
    public static final Logger LOGGER = LogManager.getLogger("larpest|hunger");

    static {
        // Before any player data is read: the state's attachment type, the food provider other jars call
        // through, and this jar's share of melee hits. Dedicated-server code loads in HungerDedicated.
        PlayerData.register(HungerState.TYPE);
        FoodState.install(HungerServer.PROVIDER);
        PlayerAttack.listen(HungerServer::onMeleeHit);
        PlayerDamage.listen(HungerServer::onDamaged);
    }

    @EventListener
    public static void registerPackets(PacketRegisterEvent event) {
        HungerPackets.register(event);
    }

    @EventListener
    public static void registerFoods(AfterBlockAndItemRegisterEvent event) {
        VanillaFoods.register();
    }

    @EventListener
    public static void init(InitEvent event) {
        Features.markInitialized(MOD_ID);
    }
}
