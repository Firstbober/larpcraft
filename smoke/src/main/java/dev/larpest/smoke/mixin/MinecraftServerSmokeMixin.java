package dev.larpest.smoke.mixin;

import dev.larpest.core.Features;
import dev.larpest.smoke.ContentChecks;
import dev.larpest.smoke.BlocksMultiplayerServerSmoke;
import dev.larpest.smoke.MultiplayerSprintServerSmoke;
import dev.larpest.smoke.SmokeChecks;
import dev.larpest.smoke.creative.CreativeMultiplayerServerSmoke;
import dev.larpest.smoke.hunger.HungerMultiplayerServerSmoke;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Dedicated-server smoke run: after a warm-up, assert the whole feature set initialized, then stop the
 * server. {@code gradle smokeServer} fails when the process exits non-zero, which happens on FAIL. With
 * {@code LARPEST_SMOKE_MULTIPLAYER} set, the server instead waits for the client run: hunger, sprint and
 * creative companions take over in that order when their jars are selected.
 */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerSmokeMixin {
    /** Server ticks after world load before asserting; lets late init and first-chunk work finish. */
    @Unique
    private static final int WARMUP_TICKS = 100;

    @Unique
    private static final boolean LARPEST_MULTIPLAYER = System.getenv("LARPEST_SMOKE_MULTIPLAYER") != null;

    /** The loopback scenario this run plays: {@code legacy} for the sprint, hunger and creative chain, or one jar. */
    @Unique
    private static final String LARPEST_SCENARIO = System.getenv("LARPEST_SMOKE_SCENARIO");

    @Unique
    private int larpest$ticks;

    @Unique
    private boolean larpest$stopping;

    @Shadow
    public abstract void stop();
    @Shadow
    private ServerCommandHandler commandHandler;


    @Inject(method = "tick", at = @At("HEAD"))
    private void larpest$beforeTick(CallbackInfo ci) {
        if (larpest$stopping || ++larpest$ticks < WARMUP_TICKS) return;
        larpest$stopping = true;

        List<String> failures = SmokeChecks.failures();
        failures.addAll(ContentChecks.failures());
        // The structures jar proves its own generation here: present with the blocks jar, absent without it.
        if (Features.isLoaded("larpest-structures")) {
            try {
                failures.addAll(dev.larpest.smoke.structures.STRUCTURESMultiplayerServerSmoke.serverChecks((MinecraftServer) (Object) this));
            } catch (RuntimeException exception) {
                // A check that throws must fail the run, not leave the runner waiting for a verdict.
                failures.add("larpest-structures: server checks threw " + exception);
            }
        }
        if (!failures.isEmpty()) {
            SmokeChecks.LOGGER.error("LARPEST-SMOKE: FAIL {}", failures);
            Runtime.getRuntime().halt(1);
        }
        SmokeChecks.LOGGER.info("LARPEST-SMOKE: OK modules={} off={}", Features.initialized(), SmokeChecks.off());
        if (!LARPEST_MULTIPLAYER) stop();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void larpest$multiplayerTick(CallbackInfo ci) {
        if (!LARPEST_MULTIPLAYER || !larpest$stopping) return;
        MinecraftServer server = (MinecraftServer) (Object) this;
        if (LARPEST_SCENARIO != null && !LARPEST_SCENARIO.equals("legacy")) {
            larpest$scenarioTick(LARPEST_SCENARIO, server);
            return;
        }
        boolean hunger = Features.isInitialized("larpest-hunger");
        boolean sprint = Features.isInitialized("larpest-sprint");
        boolean creative = Features.isEnabled("larpest-creative");
        boolean blocks = Features.isEnabled("larpest-blocks");
        if (!hunger && !sprint && !creative && !blocks) {
            // Nothing would ever stop the server, so fail now instead of waiting for a client that cannot pass.
            SmokeChecks.LOGGER.error("LARPEST-MULTIPLAYER-SMOKE: SERVER FAIL no multiplayer scenario is installed: select larpest-sprint, larpest-hunger, larpest-creative, or larpest-blocks");
            Runtime.getRuntime().halt(1);
        }
        if (creative) {
            if (hunger && !HungerMultiplayerServerSmoke.serverDone()) {
                HungerMultiplayerServerSmoke.serverTick(server);
            } else if (sprint && !MultiplayerSprintServerSmoke.serverDone()) {
                MultiplayerSprintServerSmoke.tick(server);
            } else {
                CreativeMultiplayerServerSmoke.setCommandHandler(commandHandler);
                CreativeMultiplayerServerSmoke.serverTick(server);
            }
        } else if (sprint && (!hunger || HungerMultiplayerServerSmoke.serverDone())) {
            MultiplayerSprintServerSmoke.tick(server);
        } else if (hunger) {
            HungerMultiplayerServerSmoke.serverTick(server);
        } else if (blocks) {
            BlocksMultiplayerServerSmoke.serverTick(server);
        }
    }

    @Unique
    private static void larpest$scenarioTick(String scenario, MinecraftServer server) {
        switch (scenario) {
            case "blocks" -> BlocksMultiplayerServerSmoke.serverTick(server);
            case "food" -> dev.larpest.smoke.food.FOODMultiplayerServerSmoke.serverTick(server);
            case "biomes" -> dev.larpest.smoke.biomes.BIOMESMultiplayerServerSmoke.serverTick(server);
            case "mobs" -> dev.larpest.smoke.mobs.MOBSMultiplayerServerSmoke.serverTick(server);
            case "structures" -> dev.larpest.smoke.structures.STRUCTURESMultiplayerServerSmoke.serverTick(server);
            case "legacy-off", "toggle-mismatch" -> dev.larpest.smoke.ToggleMultiplayerServerSmoke.tick(server);
            default -> { }
        }
    }
}
