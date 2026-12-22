package dev.larpest.smoke;

import dev.larpest.core.Features;
import dev.larpest.core.PlayerDataTracker;
import dev.larpest.core.data.PlayerData;
import dev.larpest.smoke.mixin.client.DisconnectedScreenAccessor;
import dev.larpest.sprint.SprintConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.entity.player.ClientPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Client half of the toggle pairs (the scenarios are named in {@link ToggleMultiplayerServerSmoke}).
 * {@value ToggleMultiplayerServerSmoke#LEGACY_OFF}: walk and jump on vanilla input while the sprint, hunger
 * and creative jars are off, then check that none of them left a key binding or player state behind.
 * {@value ToggleMultiplayerServerSmoke#MISMATCH}: core must reject the login with its module mismatch reason
 * before the client gets a player or world.
 */
public final class ToggleMultiplayerSmoke {
    private static final String HOST = "127.0.0.1";
    private static final long TIMEOUT_MS = 120_000L;
    /** The server's runway teleport lands a few ticks after join; the walk starts from where it put the player. */
    private static final int SETTLE_TICKS = 10;
    private static final int DRIVE_TICKS = 40;
    private static final double MIN_WALKED = 2.0;

    private static boolean finished;
    private static long deadline;
    private static int ticks;
    private static boolean driving;
    private static boolean restartProbeApplied;
    private static double startX;
    private static double startZ;

    private ToggleMultiplayerSmoke() {
    }

    /** Starts a normal game connection to the dev server on this machine. */
    public static void start(Minecraft client, int port) {
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        client.setScreen(new ConnectScreen(client, HOST, port));
    }

    /** Called once per client tick after the game tick. */
    public static void tick(Minecraft client) {
        if (finished) return;
        if (System.currentTimeMillis() > deadline) {
            fail(client, "timed out");
            return;
        }
        if (ToggleMultiplayerServerSmoke.MISMATCH.equals(System.getenv("LARPEST_SMOKE_SCENARIO"))) {
            mismatchTick(client);
        } else {
            offTick(client);
        }
    }

    private static void offTick(Minecraft client) {
        ClientPlayerEntity player = client.player;
        if (client.currentScreen instanceof DisconnectedScreen) {
            fail(client, "the connection was lost");
            return;
        }
        if (player == null) return;
        if (!restartProbeApplied && SmokeChecks.off().contains("larpest-sprint") && Features.isLoaded("larpest-sprint")) {
            SprintConfig.INSTANCE.root.feature.enabled = Boolean.TRUE;
            restartProbeApplied = true;
        }
        if (!driving) {
            if (++ticks < SETTLE_TICKS) return;
            driving = true;
            ticks = 0;
            startX = player.x;
            startZ = player.z;
            player.updateKey(client.options.forwardKey.code, true);
            return;
        }
        if (++ticks == 10) player.updateKey(client.options.jumpKey.code, true);
        if (ticks == 15) player.updateKey(client.options.jumpKey.code, false);
        if (ticks < DRIVE_TICKS) return;
        player.updateKey(client.options.forwardKey.code, false);
        double walked = Math.hypot(player.x - startX, player.z - startZ);
        List<String> failures = new ArrayList<>();
        if (walked < MIN_WALKED) failures.add("forward input for " + DRIVE_TICKS + " ticks moved the player only " + walked + " blocks");
        if (PlayerDataTracker.isSprinting(player)) failures.add("the sprint flag is set while larpest-sprint is off");
        if (SmokeChecks.off().contains("larpest-sprint") && Features.isLoaded("larpest-sprint")) {
            if (Features.isEnabled("larpest-sprint")) failures.add("sprint became enabled without a restart");
            if (dev.larpest.sprint.client.SprintClient.sprintKey != null) {
                failures.add("the sprint key binding exists while larpest-sprint is off");
            }
        }
        if (SmokeChecks.off().contains("larpest-hunger") && Features.isLoaded("larpest-hunger")
            && PlayerData.has(player, dev.larpest.hunger.HungerState.TYPE)) {
            failures.add("hunger state was attached while larpest-hunger is off");
        }
        if (SmokeChecks.off().contains("larpest-creative") && Features.isLoaded("larpest-creative")
            && PlayerData.has(player, dev.larpest.core.Abilities.TYPE)) {
            failures.add("abilities were attached while larpest-creative is off");
        }
        if (!failures.isEmpty()) {
            fail(client, failures.toString());
            return;
        }
        finished = true;
        SmokeChecks.LOGGER.info("LARPEST-TOGGLE: CLIENT OK off={} walked={}", SmokeChecks.off(), walked);
        System.exit(0);
    }

    private static void mismatchTick(Minecraft client) {
        if (!(client.currentScreen instanceof DisconnectedScreen screen)) return;
        finished = true;
        String reason = ((DisconnectedScreenAccessor) screen).larpest$reason();
        Set<String> off = SmokeChecks.off();
        if (client.player != null || client.world != null) {
            SmokeChecks.LOGGER.error("LARPEST-TOGGLE: CLIENT FAIL mismatch disconnect left a player or world; player={} world={}",
                client.player, client.world);
            System.exit(1);
        }
        List<String> unnamed = off.stream().filter(id -> reason == null
            || (!reason.contains(id) && !reason.contains(compactName(id)))).toList();
        if (reason == null || !reason.startsWith("Larpest modules differ.") || !reason.contains("Server:")
            || !reason.contains("Yours:") || !unnamed.isEmpty()) {
            SmokeChecks.LOGGER.error("LARPEST-TOGGLE: CLIENT FAIL disconnected for another reason; reason={} off={}", reason, off);
            System.exit(1);
        }
        SmokeChecks.LOGGER.info("LARPEST-TOGGLE: CLIENT OK mismatch={} reason={}", off, reason);
        System.exit(0);
    }

    private static String compactName(String modId) {
        return modId.startsWith("larpest-") ? modId.substring("larpest-".length()) : modId;
    }

    private static void fail(Minecraft client, String reason) {
        finished = true;
        SmokeChecks.LOGGER.error("LARPEST-TOGGLE: CLIENT FAIL {}", reason);
        if (client.getNetworkHandler() != null) client.getNetworkHandler().disconnect();
        System.exit(1);
    }
}
