package com.firstbober.larpcraft.smoke.mixin;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.BlocksGameplaySmoke;
import com.firstbober.larpcraft.smoke.client.CreativeMultiplayerClientSmoke;
import com.firstbober.larpcraft.smoke.client.GameplaySmoke;
import com.firstbober.larpcraft.smoke.mixin.client.DisconnectedScreenAccessor;
import com.firstbober.larpcraft.smoke.client.MultiplayerSprintSmoke;
import com.firstbober.larpcraft.smoke.creative.CreativeGameplaySmoke;
import com.firstbober.larpcraft.smoke.hunger.HungerGameplaySmoke;
import com.firstbober.larpcraft.smoke.client.HungerMultiplayerClientSmoke;
import com.firstbober.larpcraft.smoke.biomes.BIOMESGameplaySmoke;
import com.firstbober.larpcraft.smoke.food.FOODGameplaySmoke;
import com.firstbober.larpcraft.smoke.mobs.MOBSGameplaySmoke;
import com.firstbober.larpcraft.smoke.structures.STRUCTURESGameplaySmoke;
import net.minecraft.client.InteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screen.DisconnectedScreen;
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
 * screenshot (run/client/screenshots). With {@code LARPCRAFT_SMOKE_GAMEPLAY} it runs the selected scenario
 * sequence: {@link GameplaySmoke} for sprint, then {@link HungerGameplaySmoke} for hunger, then
 * {@link CreativeGameplaySmoke} for creative; {@link BlocksGameplaySmoke} runs when it is the only selected
 * gameplay jar. With
 * {@code LARPCRAFT_SMOKE_MULTIPLAYER} set to a port it joins the loopback server there, running hunger,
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
    private static final String LARPCRAFT_MULTIPLAYER_PORT = System.getenv("LARPCRAFT_SMOKE_MULTIPLAYER");

    /** The loopback scenario this run plays: {@code legacy} for the sprint, hunger and creative chain, or one jar. */
    @Unique
    private static final String LARPCRAFT_SCENARIO = System.getenv("LARPCRAFT_SMOKE_SCENARIO");

    @Unique
    private boolean larpcraft$titleChecked;

    @Unique
    private boolean larpcraft$disconnectLogged;

    @Unique
    private long larpcraft$deadline;

    @Unique
    private long larpcraft$titleShownAt;

    // A window on an unmanaged virtual display has no focus; smoke drives the player's input directly.
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void larpcraft$keepSmokeWorldRunning(CallbackInfo ci) {
        // The pause menu releases every key and would end a smoke-driven sprint or an emulated item use.
        if ((Features.isEnabled("larpcraft-sprint") && GameplaySmoke.started())
            || (Features.isEnabled("larpcraft-hunger") && HungerGameplaySmoke.started())
            || (Features.isEnabled("larpcraft-creative") && CreativeGameplaySmoke.started())
            || (Features.isEnabled("larpcraft-blocks") && BlocksGameplaySmoke.started())
            || (Features.isEnabled("larpcraft-food") && FOODGameplaySmoke.started())
            || (Features.isEnabled("larpcraft-biomes") && BIOMESGameplaySmoke.started())
            || (Features.isEnabled("larpcraft-mobs") && MOBSGameplaySmoke.started())
            || (Features.isEnabled("larpcraft-structures") && STRUCTURESGameplaySmoke.started())
            || LARPCRAFT_MULTIPLAYER_PORT != null) ci.cancel();
    }

    // The scenario drives the same interaction manager as a held mouse button does.
    @Redirect(method = "handleMouseDown", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/InteractionManager;cancelBlockBreaking()V"))
    private void larpcraft$keepScriptedDigHeld(InteractionManager manager) {
        if (!Features.isEnabled("larpcraft-mobs") || !MOBSGameplaySmoke.isMiningInfestedBlock()) {
            manager.cancelBlockBreaking();
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void larpcraft$afterTick(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        // The reason a connection ended is the first thing a failed pair needs; vanilla does not log it.
        if (!larpcraft$disconnectLogged && client.currentScreen instanceof DisconnectedScreen screen) {
            larpcraft$disconnectLogged = true;
            SmokeChecks.LOGGER.warn("LARPCRAFT-SMOKE: disconnected reason={}",
                ((DisconnectedScreenAccessor) screen).larpcraft$reason());
        }
        if (Features.isEnabled("larpcraft-creative") && CreativeGameplaySmoke.started()) {
            CreativeGameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-sprint") && GameplaySmoke.started()) {
            GameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-hunger") && HungerGameplaySmoke.started()) {
            HungerGameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-blocks") && BlocksGameplaySmoke.started()) {
            BlocksGameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-food") && FOODGameplaySmoke.started()) {
            FOODGameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-biomes") && BIOMESGameplaySmoke.started()) {
            BIOMESGameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-mobs") && MOBSGameplaySmoke.started()) {
            MOBSGameplaySmoke.tick(client);
            return;
        }
        if (Features.isEnabled("larpcraft-structures") && STRUCTURESGameplaySmoke.started()) {
            STRUCTURESGameplaySmoke.tick(client);
            return;
        }
        if (larpcraft$titleChecked) {
            if (LARPCRAFT_MULTIPLAYER_PORT != null) {
                if (larpcraft$ownScenario()) {
                    larpcraft$scenarioTick(client);
                } else if (Features.isEnabled("larpcraft-creative") && CreativeMultiplayerClientSmoke.started()) {
                    CreativeMultiplayerClientSmoke.tick(client);
                }
                else if (Features.isEnabled("larpcraft-hunger") && HungerMultiplayerClientSmoke.started()) HungerMultiplayerClientSmoke.tick(client);
                else if (Features.isEnabled("larpcraft-sprint")) MultiplayerSprintSmoke.tick(client);
                else if (Features.isEnabled("larpcraft-blocks")) com.firstbober.larpcraft.smoke.client.BlocksMultiplayerClientSmoke.tick(client);
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (larpcraft$deadline == 0) larpcraft$deadline = now + TIMEOUT_MS;

        if (client.currentScreen instanceof TitleScreen) {
            if (larpcraft$titleShownAt == 0) larpcraft$titleShownAt = now;
            if (now - larpcraft$titleShownAt < SETTLE_MS) return;

            larpcraft$titleChecked = true;
            List<String> failures = SmokeChecks.failures();
            String screenshot = Screenshot.take(Minecraft.getRunDirectory(), client.displayWidth, client.displayHeight);
            if (!failures.isEmpty()) {
                SmokeChecks.LOGGER.error("LARPCRAFT-CLIENT-SMOKE: FAIL {} (screenshot {})", failures, screenshot);
                System.exit(1);
            }
            SmokeChecks.LOGGER.info("LARPCRAFT-CLIENT-SMOKE: OK title screen reached, screenshot={}", screenshot);
            if (LARPCRAFT_MULTIPLAYER_PORT != null) {
                int port = Integer.parseInt(LARPCRAFT_MULTIPLAYER_PORT);
                if (larpcraft$ownScenario()) {
                    larpcraft$scenarioStart(client, port);
                } else if (Features.isEnabled("larpcraft-hunger")) HungerMultiplayerClientSmoke.start(client, port);
                else if (Features.isEnabled("larpcraft-sprint")) MultiplayerSprintSmoke.start(client, port);
                else if (Features.isEnabled("larpcraft-creative")) CreativeMultiplayerClientSmoke.start(client, port);
                else if (Features.isEnabled("larpcraft-blocks")) com.firstbober.larpcraft.smoke.client.BlocksMultiplayerClientSmoke.start(client, port);
                else System.exit(0);
            } else if (isGameplayRun()) {
                // Sprint goes first; GameplaySmoke chains the hunger scenario and that one exits the process.
                if (Features.isEnabled("larpcraft-sprint")) GameplaySmoke.start(client);
                else if (Features.isEnabled("larpcraft-hunger")) HungerGameplaySmoke.start(client, false);
                else if (Features.isEnabled("larpcraft-creative")) CreativeGameplaySmoke.start(client, false);
                else if (Features.isEnabled("larpcraft-blocks")) BlocksGameplaySmoke.start(client, false);
                else if (Features.isEnabled("larpcraft-food")) FOODGameplaySmoke.start(client, false);
                else if (Features.isEnabled("larpcraft-biomes")) BIOMESGameplaySmoke.start(client, false);
                else if (Features.isEnabled("larpcraft-mobs")) MOBSGameplaySmoke.start(client, false);
                else if (Features.isEnabled("larpcraft-structures")) STRUCTURESGameplaySmoke.start(client, false);
                else System.exit(0);
            } else {
                System.exit(0);
            }
        } else if (now > larpcraft$deadline) {
            larpcraft$titleChecked = true;
            SmokeChecks.LOGGER.error("LARPCRAFT-CLIENT-SMOKE: FAIL title screen not reached within {} ms", TIMEOUT_MS);
            System.exit(2);
        }
    }

    /** A loopback run named for one jar plays that jar's own scenario; the runner picks the jar. */
    @Unique
    private static boolean larpcraft$ownScenario() {
        return LARPCRAFT_SCENARIO != null && !LARPCRAFT_SCENARIO.equals("legacy");
    }

    @Unique
    private static void larpcraft$scenarioStart(Minecraft client, int port) {
        switch (LARPCRAFT_SCENARIO) {
            case "blocks" -> com.firstbober.larpcraft.smoke.client.BlocksMultiplayerClientSmoke.start(client, port);
            case "food" -> com.firstbober.larpcraft.smoke.food.FOODMultiplayerClientSmoke.start(client, port);
            case "biomes" -> com.firstbober.larpcraft.smoke.biomes.BIOMESMultiplayerClientSmoke.start(client, port);
            case "mobs" -> com.firstbober.larpcraft.smoke.mobs.MOBSMultiplayerClientSmoke.start(client, port);
            case "structures" -> com.firstbober.larpcraft.smoke.structures.STRUCTURESMultiplayerClientSmoke.start(client, port);
            case "legacy-off", "toggle-mismatch" -> com.firstbober.larpcraft.smoke.ToggleMultiplayerSmoke.start(client, port);
            default -> System.exit(0);
        }
    }

    @Unique
    private static void larpcraft$scenarioTick(Minecraft client) {
        switch (LARPCRAFT_SCENARIO) {
            case "blocks" -> com.firstbober.larpcraft.smoke.client.BlocksMultiplayerClientSmoke.tick(client);
            case "food" -> com.firstbober.larpcraft.smoke.food.FOODMultiplayerClientSmoke.tick(client);
            case "biomes" -> com.firstbober.larpcraft.smoke.biomes.BIOMESMultiplayerClientSmoke.tick(client);
            case "mobs" -> com.firstbober.larpcraft.smoke.mobs.MOBSMultiplayerClientSmoke.tick(client);
            case "structures" -> com.firstbober.larpcraft.smoke.structures.STRUCTURESMultiplayerClientSmoke.tick(client);
            case "legacy-off", "toggle-mismatch" -> com.firstbober.larpcraft.smoke.ToggleMultiplayerSmoke.tick(client);
            default -> System.exit(0);
        }
    }

    @Unique
    private static boolean isGameplayRun() {
        return Boolean.parseBoolean(System.getenv("LARPCRAFT_SMOKE_GAMEPLAY"));
    }
}
