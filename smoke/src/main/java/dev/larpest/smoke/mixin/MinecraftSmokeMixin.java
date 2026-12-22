package dev.larpest.smoke.mixin;

import dev.larpest.core.Features;
import dev.larpest.smoke.SmokeChecks;
import dev.larpest.smoke.client.BlocksGameplaySmoke;
import dev.larpest.smoke.client.CreativeMultiplayerClientSmoke;
import dev.larpest.smoke.client.GameplaySmoke;
import dev.larpest.smoke.client.MultiplayerSprintSmoke;
import dev.larpest.smoke.creative.CreativeGameplaySmoke;
import dev.larpest.smoke.hunger.HungerGameplaySmoke;
import dev.larpest.smoke.client.HungerMultiplayerClientSmoke;
import dev.larpest.smoke.biomes.BIOMESGameplaySmoke;
import dev.larpest.smoke.food.FOODGameplaySmoke;
import dev.larpest.smoke.mobs.MOBSGameplaySmoke;
import dev.larpest.smoke.structures.STRUCTURESGameplaySmoke;
import net.minecraft.client.InteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Client smoke run: boots until the title screen is shown, waits for it to settle, asserts, captures a
 * screenshot (run/client/screenshots). With {@code LARPEST_SMOKE_GAMEPLAY} it runs the selected scenario
 * sequence: {@link GameplaySmoke} for sprint, then {@link HungerGameplaySmoke} for hunger, then
 * {@link CreativeGameplaySmoke} for creative; {@link BlocksGameplaySmoke} runs when it is the only selected
 * gameplay jar. With
 * {@code LARPEST_SMOKE_MULTIPLAYER} set to a port it joins the loopback server there, running hunger,
 * sprint and creative in that order on one connection when selected; without a scenario it exits here.
 * The process ends after the last verdict. Fails when the title screen is not reached before the timeout,
 * for example when a mixin or
 * resource loader breaks startup.
 */
@Mixin(Minecraft.class)
abstract class MinecraftSmokeMixin {
    @Unique
    private static final long TIMEOUT_MS = 240_000;

    /** Let the title screen finish drawing before the screenshot is taken. */
    @Unique
    private static final long SETTLE_MS = 1500;

    @Unique
    private static final String LARPEST_MULTIPLAYER_PORT = System.getenv("LARPEST_SMOKE_MULTIPLAYER");

    /** The loopback scenario this run plays: {@code legacy} for the sprint, hunger and creative chain, or one jar. */
    @Unique
    private static final String LARPEST_SCENARIO = System.getenv("LARPEST_SMOKE_SCENARIO");

    @Unique
    private boolean larpest$titleChecked;

    @Unique
    private long larpest$deadline;

    @Unique
    private long larpest$titleShownAt;

    // A window on an unmanaged virtual display has no focus; smoke drives the player's input directly.
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void larpest$keepSmokeWorldRunning(CallbackInfo ci) {
        // The pause menu releases every key and would end a smoke-driven sprint or an emulated item use.
        if ((Features.isLoaded("larpest-sprint") && GameplaySmoke.started())
            || (Features.isLoaded("larpest-hunger") && HungerGameplaySmoke.started())
            || (Features.isLoaded("larpest-creative") && CreativeGameplaySmoke.started())
            || (Features.isLoaded("larpest-b18-blocks") && BlocksGameplaySmoke.started())
            || (Features.isLoaded("larpest-b18-food") && FOODGameplaySmoke.started())
            || (Features.isLoaded("larpest-b18-biomes") && BIOMESGameplaySmoke.started())
            || (Features.isLoaded("larpest-b18-mobs") && MOBSGameplaySmoke.started())
            || (Features.isLoaded("larpest-b18-structures") && STRUCTURESGameplaySmoke.started())
            || LARPEST_MULTIPLAYER_PORT != null) ci.cancel();
    }

    // The scenario drives the same interaction manager as a held mouse button does.
    @Redirect(method = "handleMouseDown", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/InteractionManager;cancelBlockBreaking()V"))
    private void larpest$keepScriptedDigHeld(InteractionManager manager) {
        if (!Features.isLoaded("larpest-b18-mobs") || !MOBSGameplaySmoke.isMiningInfestedBlock()) {
            manager.cancelBlockBreaking();
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void larpest$afterTick(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        if (Features.isLoaded("larpest-creative") && CreativeGameplaySmoke.started()) {
            CreativeGameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-sprint") && GameplaySmoke.started()) {
            GameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-hunger") && HungerGameplaySmoke.started()) {
            HungerGameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-b18-blocks") && BlocksGameplaySmoke.started()) {
            BlocksGameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-b18-food") && FOODGameplaySmoke.started()) {
            FOODGameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-b18-biomes") && BIOMESGameplaySmoke.started()) {
            BIOMESGameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-b18-mobs") && MOBSGameplaySmoke.started()) {
            MOBSGameplaySmoke.tick(client);
            return;
        }
        if (Features.isLoaded("larpest-b18-structures") && STRUCTURESGameplaySmoke.started()) {
            STRUCTURESGameplaySmoke.tick(client);
            return;
        }
        if (larpest$titleChecked) {
            if (LARPEST_MULTIPLAYER_PORT != null) {
                if (larpest$ownScenario()) {
                    larpest$scenarioTick(client);
                } else if (Features.isLoaded("larpest-creative") && CreativeMultiplayerClientSmoke.started()) {
                    CreativeMultiplayerClientSmoke.tick(client);
                }
                else if (Features.isLoaded("larpest-hunger") && HungerMultiplayerClientSmoke.started()) HungerMultiplayerClientSmoke.tick(client);
                else if (Features.isLoaded("larpest-sprint")) MultiplayerSprintSmoke.tick(client);
                else if (Features.isLoaded("larpest-b18-blocks")) dev.larpest.smoke.client.BlocksMultiplayerClientSmoke.tick(client);
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (larpest$deadline == 0) larpest$deadline = now + TIMEOUT_MS;

        if (client.currentScreen instanceof TitleScreen) {
            if (larpest$titleShownAt == 0) larpest$titleShownAt = now;
            if (now - larpest$titleShownAt < SETTLE_MS) return;

            larpest$titleChecked = true;
            List<String> failures = SmokeChecks.failures();
            String screenshot = Screenshot.take(Minecraft.getRunDirectory(), client.displayWidth, client.displayHeight);
            if (!failures.isEmpty()) {
                SmokeChecks.LOGGER.error("LARPEST-CLIENT-SMOKE: FAIL {} (screenshot {})", failures, screenshot);
                System.exit(1);
            }
            SmokeChecks.LOGGER.info("LARPEST-CLIENT-SMOKE: OK title screen reached, screenshot={}", screenshot);
            if (LARPEST_MULTIPLAYER_PORT != null) {
                int port = Integer.parseInt(LARPEST_MULTIPLAYER_PORT);
                if (larpest$ownScenario()) {
                    larpest$scenarioStart(client, port);
                } else if (Features.isLoaded("larpest-hunger")) HungerMultiplayerClientSmoke.start(client, port);
                else if (Features.isLoaded("larpest-sprint")) MultiplayerSprintSmoke.start(client, port);
                else if (Features.isLoaded("larpest-creative")) CreativeMultiplayerClientSmoke.start(client, port);
                else if (Features.isLoaded("larpest-b18-blocks")) dev.larpest.smoke.client.BlocksMultiplayerClientSmoke.start(client, port);
                else System.exit(0);
            } else if (isGameplayRun()) {
                // Sprint goes first; GameplaySmoke chains the hunger scenario and that one exits the process.
                if (Features.isLoaded("larpest-sprint")) GameplaySmoke.start(client);
                else if (Features.isLoaded("larpest-hunger")) HungerGameplaySmoke.start(client, false);
                else if (Features.isLoaded("larpest-creative")) CreativeGameplaySmoke.start(client, false);
                else if (Features.isLoaded("larpest-b18-blocks")) BlocksGameplaySmoke.start(client, false);
                else if (Features.isLoaded("larpest-b18-food")) FOODGameplaySmoke.start(client, false);
                else if (Features.isLoaded("larpest-b18-biomes")) BIOMESGameplaySmoke.start(client, false);
                else if (Features.isLoaded("larpest-b18-mobs")) MOBSGameplaySmoke.start(client, false);
                else if (Features.isLoaded("larpest-b18-structures")) STRUCTURESGameplaySmoke.start(client, false);
                else System.exit(0);
            } else {
                System.exit(0);
            }
        } else if (now > larpest$deadline) {
            larpest$titleChecked = true;
            SmokeChecks.LOGGER.error("LARPEST-CLIENT-SMOKE: FAIL title screen not reached within {} ms", TIMEOUT_MS);
            System.exit(2);
        }
    }

    /** A loopback run named for one jar plays that jar's own scenario; the runner picks the jar. */
    @Unique
    private static boolean larpest$ownScenario() {
        return LARPEST_SCENARIO != null && !LARPEST_SCENARIO.equals("legacy");
    }

    @Unique
    private static void larpest$scenarioStart(Minecraft client, int port) {
        switch (LARPEST_SCENARIO) {
            case "b18-blocks" -> dev.larpest.smoke.client.BlocksMultiplayerClientSmoke.start(client, port);
            case "b18-food" -> dev.larpest.smoke.food.FOODMultiplayerClientSmoke.start(client, port);
            case "b18-biomes" -> dev.larpest.smoke.biomes.BIOMESMultiplayerClientSmoke.start(client, port);
            case "b18-mobs" -> dev.larpest.smoke.mobs.MOBSMultiplayerClientSmoke.start(client, port);
            case "b18-structures" -> dev.larpest.smoke.structures.STRUCTURESMultiplayerClientSmoke.start(client, port);
            default -> System.exit(0);
        }
    }

    @Unique
    private static void larpest$scenarioTick(Minecraft client) {
        switch (LARPEST_SCENARIO) {
            case "b18-blocks" -> dev.larpest.smoke.client.BlocksMultiplayerClientSmoke.tick(client);
            case "b18-food" -> dev.larpest.smoke.food.FOODMultiplayerClientSmoke.tick(client);
            case "b18-biomes" -> dev.larpest.smoke.biomes.BIOMESMultiplayerClientSmoke.tick(client);
            case "b18-mobs" -> dev.larpest.smoke.mobs.MOBSMultiplayerClientSmoke.tick(client);
            case "b18-structures" -> dev.larpest.smoke.structures.STRUCTURESMultiplayerClientSmoke.tick(client);
            default -> System.exit(0);
        }
    }

    @Unique
    private static boolean isGameplayRun() {
        return Boolean.parseBoolean(System.getenv("LARPEST_SMOKE_GAMEPLAY"));
    }
}
