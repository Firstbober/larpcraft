package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.client.SprintClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;

/**
 * Localhost multiplayer sprint smoke. The server-side companion independently verifies the same transitions
 * on its real {@code ServerPlayerEntity}; this client drives them through the normal game connection and input.
 * When the hunger smoke runs first it opens the connection, and this smoke continues on it through
 * {@link #resume}.
 */
@Environment(EnvType.CLIENT)
public final class MultiplayerSprintSmoke {
    private static final String HOST = "127.0.0.1";
    private static final long TIMEOUT_MS = 120_000L;
    private static final int MAX_GROUND_WAIT_TICKS = 200;
    private static final int GROUND_SETTLE_TICKS = 5;
    private static final int MAX_CONFIG_SYNC_WAIT_TICKS = 80;
    private static final int MAX_START_WAIT_TICKS = 80;
    private static final int MAX_STOP_WAIT_TICKS = 40;
    private static final int SPRINT_HOLD_TICKS = 12;
    private static final int STOP_SETTLE_TICKS = 5;
    private static final int REFUSED_START_TICKS = 12;
    private static final int MAX_LEAVE_WAIT_TICKS = 40;

    private enum Phase { IDLE, WAIT_FOR_JOIN, WAIT_FOR_CONFIG_SYNC, WAIT_FOR_GROUND, SPRINTING, STOPPING, REFUSED_START, LEAVING, DONE }

    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int phaseTicks;
    private static int sprintTicks;
    private static int stopTicks;
    private static int groundTicks;
    private static int refusedSprintTicks;
    private static int expectedMinFoodToSprint = -1;
    private static int localMinFoodToSprint;
    private static boolean joined;
    private static boolean foodThresholdVerified;
    private static boolean sprintStarted;
    private static boolean sprintStopped;

    private MultiplayerSprintSmoke() {
    }

    /** The threshold as the local file has it; read before a connection lets the server's value in. */
    public static int localFoodThreshold() {
        return SprintConfig.minFoodToSprint();
    }

    /** Starts a normal game connection to the dev server on this machine. */
    public static void start(Minecraft client, int port) {
        int localThreshold = localFoodThreshold();
        client.setScreen(new ConnectScreen(client, HOST, port));
        begin(expectedFoodThreshold(), localThreshold);
    }

    /**
     * Continues on the connection the hunger smoke already opened, as if the player had just joined: the server
     * refuses a second login of the same name, so no new connection is made.
     */
    public static void resume(int localThreshold) {
        begin(expectedFoodThreshold(), localThreshold);
    }

    /** The server-synced threshold this run expects, or a negative value to skip the synchronization assertion. */
    private static int expectedFoodThreshold() {
        String expectedFood = System.getenv("LARPCRAFT_SMOKE_EXPECTED_FOOD");
        return expectedFood == null || expectedFood.isBlank() ? -1 : Integer.parseInt(expectedFood);
    }

    private static void begin(int expectedMinFoodToSprint, int localThreshold) {
        phase = Phase.WAIT_FOR_JOIN;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phaseTicks = 0;
        sprintTicks = 0;
        stopTicks = 0;
        groundTicks = 0;
        refusedSprintTicks = 0;
        MultiplayerSprintSmoke.expectedMinFoodToSprint = expectedMinFoodToSprint;
        localMinFoodToSprint = localThreshold;
        joined = false;
        foodThresholdVerified = expectedMinFoodToSprint < 0;
        sprintStarted = false;
        sprintStopped = false;
    }

    /** Called once per client tick after the game tick. */
    public static void tick(Minecraft client) {
        if (phase == Phase.IDLE || phase == Phase.DONE) return;
        if (System.currentTimeMillis() > deadline) {
            fail(client, "timed out in " + phase);
            return;
        }
        if (client.currentScreen instanceof DisconnectedScreen && phase != Phase.LEAVING) {
            fail(client, "connection was rejected or lost before the smoke completed");
            return;
        }

        ClientPlayerEntity player = client.player;
        if (phase == Phase.LEAVING) {
            waitForLeave(client);
            return;
        }
        if (phase == Phase.WAIT_FOR_JOIN) {
            // The local player of a server world is still a ClientPlayerEntity, on a remote world.
            if (player == null || !player.world.isRemote) return;
            if (PlayerDataTracker.isSprinting(player)) {
                fail(client, "joined with sprint already set");
                return;
            }
            joined = true;
            player.releaseAllKeys();
            phase = foodThresholdVerified ? Phase.WAIT_FOR_GROUND : Phase.WAIT_FOR_CONFIG_SYNC;
            phaseTicks = 0;
            return;
        }
        if (player == null) {
            fail(client, "player disappeared during " + phase);
            return;
        }

        switch (phase) {
            case WAIT_FOR_CONFIG_SYNC -> waitForConfigSync(client);
            case WAIT_FOR_GROUND -> waitForGround(client, player);
            case SPRINTING -> sprint(client, player);
            case STOPPING -> stop(client, player);
            case REFUSED_START -> refusedStart(client, player);
            default -> {
            }
        }
    }

    private static void waitForConfigSync(Minecraft client) {
        int observed = SprintConfig.minFoodToSprint();
        if (observed == expectedMinFoodToSprint) {
            foodThresholdVerified = true;
            phase = Phase.WAIT_FOR_GROUND;
            phaseTicks = 0;
        } else if (++phaseTicks > MAX_CONFIG_SYNC_WAIT_TICKS) {
            fail(client, "server did not sync minFoodToSprint=" + expectedMinFoodToSprint
                + " on join; observed " + observed);
        }
    }

    private static void waitForGround(Minecraft client, ClientPlayerEntity player) {
        if (++phaseTicks > MAX_GROUND_WAIT_TICKS) {
            fail(client, "joined but did not reach playable ground");
            return;
        }
        if (!player.onGround || client.currentScreen != null) {
            groundTicks = 0;
            return;
        }
        if (SprintClient.sprintKey == null) {
            fail(client, "sprint key binding was not registered");
            return;
        }
        // The server teleports the player onto its runway; let the block updates finish arriving.
        if (++groundTicks < GROUND_SETTLE_TICKS) return;

        phase = Phase.SPRINTING;
        phaseTicks = 0;
        player.updateKey(client.options.forwardKey.code, true);
        player.updateKey(SprintClient.sprintKey.code, true);
    }

    private static void sprint(Minecraft client, ClientPlayerEntity player) {
        phaseTicks++;
        if (PlayerDataTracker.isSprinting(player)) {
            sprintStarted = true;
            sprintTicks++;
            if (sprintTicks >= SPRINT_HOLD_TICKS) {
                player.updateKey(client.options.forwardKey.code, false);
                player.updateKey(SprintClient.sprintKey.code, false);
                phase = Phase.STOPPING;
                phaseTicks = 0;
            }
        } else if (sprintStarted) {
            fail(client, "sprint ended while forward and sprint were still held (y=" + player.y + ", onGround="
                + player.onGround + ", horizontalCollision=" + player.horizontalCollision + ")");
        } else if (phaseTicks > MAX_START_WAIT_TICKS) {
            fail(client, "forward and sprint input did not start sprinting");
        }
    }

    private static void stop(Minecraft client, ClientPlayerEntity player) {
        phaseTicks++;
        if (PlayerDataTracker.isSprinting(player)) {
            if (phaseTicks > MAX_STOP_WAIT_TICKS) {
                fail(client, "sprint flag remained set after forward and sprint were released");
            }
            return;
        }
        sprintStopped = true;
        if (++stopTicks >= STOP_SETTLE_TICKS) {
            phase = Phase.REFUSED_START;
            phaseTicks = 0;
        }
    }

    /**
     * The server now reads food 0 and refuses every start while this client asks again. The refusal has to
     * reach this player: once the keys are released the flag must be off.
     */
    private static void refusedStart(Minecraft client, ClientPlayerEntity player) {
        int tick = phaseTicks++;
        if (tick == 0) {
            player.updateKey(client.options.forwardKey.code, true);
            player.updateKey(SprintClient.sprintKey.code, true);
        } else if (tick < REFUSED_START_TICKS) {
            if (PlayerDataTracker.isSprinting(player)) refusedSprintTicks++;
        } else if (tick == REFUSED_START_TICKS) {
            player.updateKey(client.options.forwardKey.code, false);
            player.updateKey(SprintClient.sprintKey.code, false);
        } else if (tick >= REFUSED_START_TICKS + 2) {
            if (PlayerDataTracker.isSprinting(player)) {
                fail(client, "sprint flag was still on two ticks after the server had refused the start and the keys were released");
                return;
            }
            finish(client);
        }
    }

    private static void finish(Minecraft client) {
        if (!joined || !foodThresholdVerified || !sprintStarted || !sprintStopped) {
            fail(client, "join/config-sync/start/stop assertions were incomplete");
            return;
        }
        if (Features.isEnabled("larpcraft-creative")) {
            phase = Phase.DONE;
            reportSuccess(localMinFoodToSprint);
            int port = Integer.parseInt(System.getenv("LARPCRAFT_SMOKE_MULTIPLAYER"));
            CreativeMultiplayerClientSmoke.start(client, port);
            return;
        }
        phase = Phase.LEAVING;
        phaseTicks = 0;
        client.world.disconnect();
        client.setWorld(null);
    }

    /** Leaving a server puts the local file's values back; they must not leak into the next singleplayer world. */
    private static void waitForLeave(Minecraft client) {
        int restored = SprintConfig.minFoodToSprint();
        if (client.player != null || restored != localMinFoodToSprint) {
            if (++phaseTicks > MAX_LEAVE_WAIT_TICKS) {
                fail(client, "minFoodToSprint is " + restored + " after leaving the server; the local value is "
                    + localMinFoodToSprint);
            }
            return;
        }
        phase = Phase.DONE;
        reportSuccess(restored);
        System.exit(0);
    }

    private static void reportSuccess(int restored) {
        SmokeChecks.LOGGER.info(
            "LARPCRAFT-MULTIPLAYER-SMOKE: CLIENT OK joined={} foodThresholdVerified={} minFoodToSprint={} sprintStart={} sprintStop={} refusedSprintTicks={} localMinFoodToSprint={}",
            joined, foodThresholdVerified, expectedMinFoodToSprint < 0 ? "not-requested" : expectedMinFoodToSprint,
            sprintStarted, sprintStopped, refusedSprintTicks, restored);
    }

    private static void fail(Minecraft client, String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error(
            "LARPCRAFT-MULTIPLAYER-SMOKE: CLIENT FAIL {} joined={} sprintStart={} sprintStop={}",
            reason, joined, sprintStarted, sprintStopped);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(1);
    }
}
