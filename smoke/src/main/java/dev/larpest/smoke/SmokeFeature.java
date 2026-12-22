package dev.larpest.smoke;

import dev.larpest.core.Features;
import dev.larpest.core.FoodState;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.event.registry.AfterBlockAndItemRegisterEvent;

/**
 * Installs the smoke runs' stand-in food providers for sprint's scenarios when no hunger system is
 * present, so {@code larpest-hunger} can install its own: the gameplay smoke's fixture for the explicit
 * {@code LARPEST_SMOKE_FOOD=true} run, and {@link #SERVER_FOOD} on the multiplayer smoke's dedicated server.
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
        if (!Features.isEnabled("larpest-sprint") || FoodState.isInstalled()
            || Features.isEnabled("larpest-hunger")) return;
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            if (isMultiplayerRun()) FoodState.install(SERVER_FOOD);
        } else if (isGameplayRun() && isFoodFixtureRun()) {
            FoodState.install(dev.larpest.smoke.client.GameplaySmoke.FOOD);
        }
    }

    private static boolean isGameplayRun() {
        return Boolean.parseBoolean(System.getenv("LARPEST_SMOKE_GAMEPLAY"));
    }

    private static boolean isFoodFixtureRun() {
        return Boolean.parseBoolean(System.getenv("LARPEST_SMOKE_FOOD"));
    }

    private static boolean isMultiplayerRun() {
        return System.getenv("LARPEST_SMOKE_MULTIPLAYER") != null;
    }
}
