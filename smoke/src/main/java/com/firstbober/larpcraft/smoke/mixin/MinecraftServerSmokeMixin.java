package com.firstbober.larpcraft.smoke.mixin;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.ContentChecks;
import com.firstbober.larpcraft.smoke.BlocksMultiplayerServerSmoke;
import com.firstbober.larpcraft.smoke.MultiplayerSprintServerSmoke;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.creative.CreativeMultiplayerServerSmoke;
import com.firstbober.larpcraft.smoke.hunger.HungerMultiplayerServerSmoke;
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
 * {@code LARPCRAFT_SMOKE_MULTIPLAYER} set, the server instead waits for the client run: hunger, sprint and
 * creative companions take over in that order when their jars are selected.
 */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerSmokeMixin {
    /** Server ticks after world load before asserting; lets late init and first-chunk work finish. */
    @Unique
    private static final int WARMUP_TICKS = 100;

    @Unique
    private static final boolean LARPCRAFT_MULTIPLAYER = System.getenv("LARPCRAFT_SMOKE_MULTIPLAYER") != null;

    /** The loopback scenario this run plays: {@code legacy} for the sprint, hunger and creative chain, or one jar. */
    @Unique
    private static final String LARPCRAFT_SCENARIO = System.getenv("LARPCRAFT_SMOKE_SCENARIO");

    @Unique
    private int larpcraft$ticks;

    @Unique
    private boolean larpcraft$stopping;

    @Shadow
    public abstract void stop();
    @Shadow
    private ServerCommandHandler commandHandler;


    @Inject(method = "tick", at = @At("HEAD"))
    private void larpcraft$beforeTick(CallbackInfo ci) {
        if (larpcraft$stopping || ++larpcraft$ticks < WARMUP_TICKS) return;
        larpcraft$stopping = true;

        List<String> failures = SmokeChecks.failures();
        failures.addAll(ContentChecks.failures());
        // The structures jar proves its own generation here: present with the blocks jar, absent without it.
        if (Features.isLoaded("larpcraft-structures")) {
            try {
                failures.addAll(com.firstbober.larpcraft.smoke.structures.STRUCTURESMultiplayerServerSmoke.serverChecks((MinecraftServer) (Object) this));
            } catch (RuntimeException exception) {
                // A check that throws must fail the run, not leave the runner waiting for a verdict.
                failures.add("larpcraft-structures: server checks threw " + exception);
            }
        }
        if (!failures.isEmpty()) {
            SmokeChecks.LOGGER.error("LARPCRAFT-SMOKE: FAIL {}", failures);
            Runtime.getRuntime().halt(1);
        }
        SmokeChecks.LOGGER.info("LARPCRAFT-SMOKE: OK modules={} off={}", Features.initialized(), SmokeChecks.off());
        if (!LARPCRAFT_MULTIPLAYER) stop();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void larpcraft$multiplayerTick(CallbackInfo ci) {
        if (!LARPCRAFT_MULTIPLAYER || !larpcraft$stopping) return;
        MinecraftServer server = (MinecraftServer) (Object) this;
        if (LARPCRAFT_SCENARIO != null && !LARPCRAFT_SCENARIO.equals("legacy")) {
            larpcraft$scenarioTick(LARPCRAFT_SCENARIO, server);
            return;
        }
        boolean hunger = Features.isInitialized("larpcraft-hunger");
        boolean sprint = Features.isInitialized("larpcraft-sprint");
        boolean creative = Features.isEnabled("larpcraft-creative");
        boolean blocks = Features.isEnabled("larpcraft-blocks");
        if (!hunger && !sprint && !creative && !blocks) {
            // Nothing would ever stop the server, so fail now instead of waiting for a client that cannot pass.
            SmokeChecks.LOGGER.error("LARPCRAFT-MULTIPLAYER-SMOKE: SERVER FAIL no multiplayer scenario is installed: select larpcraft-sprint, larpcraft-hunger, larpcraft-creative, or larpcraft-blocks");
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
    private static void larpcraft$scenarioTick(String scenario, MinecraftServer server) {
        switch (scenario) {
            case "blocks" -> BlocksMultiplayerServerSmoke.serverTick(server);
            case "food" -> com.firstbober.larpcraft.smoke.food.FOODMultiplayerServerSmoke.serverTick(server);
            case "biomes" -> com.firstbober.larpcraft.smoke.biomes.BIOMESMultiplayerServerSmoke.serverTick(server);
            case "mobs" -> com.firstbober.larpcraft.smoke.mobs.MOBSMultiplayerServerSmoke.serverTick(server);
            case "structures" -> com.firstbober.larpcraft.smoke.structures.STRUCTURESMultiplayerServerSmoke.serverTick(server);
            case "legacy-off", "toggle-mismatch" -> com.firstbober.larpcraft.smoke.ToggleMultiplayerServerSmoke.tick(server);
            default -> { }
        }
    }
}
