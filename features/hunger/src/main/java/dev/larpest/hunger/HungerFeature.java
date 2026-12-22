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

    public HungerFeature() {
        Features.registerToggle(MOD_ID, HungerConfig::enabled);
    }

    @EventListener
    public static void registerPackets(PacketRegisterEvent event) {
        if (!HungerConfig.enabled()) return;
        HungerPackets.register(event);
    }

    @EventListener
    public static void registerFoods(AfterBlockAndItemRegisterEvent event) {
        if (!HungerConfig.enabled()) return;
        PlayerData.register(HungerState.TYPE);
        FoodState.install(HungerServer.PROVIDER);
        PlayerAttack.listen(HungerServer::onMeleeHit);
        PlayerDamage.listen(HungerServer::onDamaged);
        VanillaFoods.register();
    }

    @EventListener
    public static void init(InitEvent event) {
        if (!HungerConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }
}
