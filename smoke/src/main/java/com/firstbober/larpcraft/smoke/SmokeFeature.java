package com.firstbober.larpcraft.smoke;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodState;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.event.registry.AfterBlockAndItemRegisterEvent;

/**
 * Installs the smoke runs' stand-in food providers for sprint's scenarios when no hunger system is
 * present, so {@code larpcraft-hunger} can install its own: the gameplay smoke's fixture for the explicit
 * {@code LARPCRAFT_SMOKE_FOOD=true} run, and {@link #SERVER_FOOD} on the multiplayer smoke's dedicated server.
 * With sprint off nothing uses food state, so none is installed and off still equals absent.
 */
public final class SmokeFeature {
    /** Food level the multiplayer smoke's server reports, and the exhaustion charged through it. */
    static int serverFood = 20;
    static float serverExhaustion;

    private static final FoodState.Provider SERVER_FOOD = new FoodState.Provider() {
        @Override
        public int foodLevel(PlayerEntity player) {
            return serverFood;
        }

        @Override
        public void addExhaustion(PlayerEntity player, float amount) {
            serverExhaustion += amount;
        }
    };

    public SmokeFeature() {
    }

    @EventListener
    public static void installFixture(AfterBlockAndItemRegisterEvent event) {
        if (!Features.isEnabled("larpcraft-sprint") || FoodState.isInstalled()
            || Features.isEnabled("larpcraft-hunger")) return;
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            if (isMultiplayerRun()) FoodState.install(SERVER_FOOD);
        } else if (isGameplayRun() && isFoodFixtureRun()) {
            FoodState.install(com.firstbober.larpcraft.smoke.client.GameplaySmoke.FOOD);
        }
    }

    private static boolean isGameplayRun() {
        return Boolean.parseBoolean(System.getenv("LARPCRAFT_SMOKE_GAMEPLAY"));
    }

    private static boolean isFoodFixtureRun() {
        return Boolean.parseBoolean(System.getenv("LARPCRAFT_SMOKE_FOOD"));
    }

    private static boolean isMultiplayerRun() {
        return System.getenv("LARPCRAFT_SMOKE_MULTIPLAYER") != null;
    }
}
