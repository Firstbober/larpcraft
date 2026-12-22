package com.firstbober.larpcraft.smoke;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.hunger.HungerState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/**
 * Server-side companion to {@code MultiplayerSprintSmoke}. Called from the dedicated server tick only for
 * the localhost multiplayer smoke run. It observes the authoritative sprint flag, the exhaustion charged for
 * it, and that a start at food 0 is refused, until the client disconnects. Food comes from the stand-in
 * provider, or from {@code larpcraft-hunger}'s real player state when that jar is installed.
 */
@Environment(EnvType.SERVER)
public final class MultiplayerSprintServerSmoke {
    private static final long TIMEOUT_MS = 150_000L;

    private static final int RUNWAY_Y = 100;
    private static final int RUNWAY_LENGTH = 48;
    private static final int RUNWAY_HALF_WIDTH = 2;
    private static final int RUNWAY_CLEARANCE = 5;

    private static long deadline;
    private static boolean joined;
    private static boolean initiallyStopped;
    private static boolean sprintStarted;
    private static boolean sprintStopped;
    private static boolean finished;
    private static ServerPlayerEntity joinedPlayer;
    private static boolean serverDone;
    private static int refusedTicks;
    private static float exhaustionAtStart;
    private static float exhaustionAtStop;
    private static float absoluteExhaustionAtStop;

    private MultiplayerSprintServerSmoke() {
    }

    /** True when the sprint phase hands its still-open connection to creative. */
    public static boolean serverDone() {
        return serverDone;
    }

    /** Called at the end of each server tick while multiplayer smoke mode is enabled. */
    public static void tick(MinecraftServer server) {
        if (finished) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;

        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (player != null) {
            boolean sprinting = PlayerDataTracker.isSprinting(player);
            if (!joined) {
                joined = true;
                joinedPlayer = player;
                initiallyStopped = !sprinting;
                if (!initiallyStopped) {
                    fail("newly joined player was already sprinting");
                    return;
                }
                prepareRunway(player);
            }
            if (sprinting) {
                if (sprintStopped) {
                    fail("accepted a sprint start while the player's food was 0");
                    return;
                }
                if (!sprintStarted) exhaustionAtStart = currentExhaustion(player);
                sprintStarted = true;
            } else if (sprintStarted && !sprintStopped) {
                sprintStopped = true;
                absoluteExhaustionAtStop = currentExhaustion(player);
                exhaustionAtStop = absoluteExhaustionAtStop - exhaustionAtStart;
                if (exhaustionAtStop <= 0.0F) {
                    fail("the accepted sprint charged no exhaustion on the server");
                    return;
                }
                // The client asks again; from here every start must be refused.
                setFood(player, 0);
            }
            if (Features.isEnabled("larpcraft-creative") && sprintStopped && !sprinting && ++refusedTicks >= 20) {
                finished = true;
                serverDone = true;
                SmokeChecks.LOGGER.info(
                    "LARPCRAFT-MULTIPLAYER-SMOKE: SERVER OK joined={} initiallyStopped={} sprintStart={} sprintStop={} sprintExhaustionDelta={} refusedStartHeld=true creativeHandoff=true",
                    joined, initiallyStopped, sprintStarted, sprintStopped, exhaustionAtStop);
                return;
            }
        } else if (joined) {
            if (initiallyStopped && sprintStarted && sprintStopped
                && close(currentExhaustion(joinedPlayer), absoluteExhaustionAtStop)) {
                finished = true;
                SmokeChecks.LOGGER.info(
                    "LARPCRAFT-MULTIPLAYER-SMOKE: SERVER OK joined={} initiallyStopped={} sprintStart={} sprintStop={} sprintExhaustionDelta={} refusedStartHeld=true clientDisconnected=true",
                    joined, initiallyStopped, sprintStarted, sprintStopped, exhaustionAtStop);
                server.stop();
                return;
            }
            fail("client disconnected before the server observed join/start/stop, the accepted sprint charged "
                + "no exhaustion, or a refused start was charged; exhaustion=" + currentExhaustion(joinedPlayer)
                + " atStop=" + absoluteExhaustionAtStop);
            return;
        }

        if (System.currentTimeMillis() > deadline) {
            fail("timed out waiting for client join/start/stop/disconnect; joined=" + joined
                + " initiallyStopped=" + initiallyStopped + " sprintStart=" + sprintStarted
                + " sprintStop=" + sprintStopped);
        }
    }

    /** The exhaustion a sprint charged: the hunger state's change over the sprint, or the stand-in provider's record. */
    private static float currentExhaustion(ServerPlayerEntity player) {
        return Features.isEnabled("larpcraft-hunger") ? HungerState.get(player).exhaustion : SmokeFeature.serverExhaustion;
    }

    /** Food 0 on the authority: the hunger state, or the stand-in provider's fixed level. */
    private static void setFood(ServerPlayerEntity player, int value) {
        if (Features.isEnabled("larpcraft-hunger")) HungerState.get(player).food = value;
        else SmokeFeature.serverFood = value;
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) < 0.0001F;
    }

    /**
     * A flat stone strip high above the spawn, reached by teleport. Natural terrain ends a sprint on its
     * first collision, and the player arrives facing +z.
     */
    private static void prepareRunway(ServerPlayerEntity player) {
        World world = player.world;
        double x = MathHelper.floor(player.x) + 0.5;
        double z = MathHelper.floor(player.z) + 0.5;
        int x0 = MathHelper.floor(x) - RUNWAY_HALF_WIDTH;
        int z0 = MathHelper.floor(z) - RUNWAY_HALF_WIDTH;
        for (int bx = x0; bx <= x0 + RUNWAY_HALF_WIDTH * 2; bx++) {
            for (int bz = z0; bz <= z0 + RUNWAY_HALF_WIDTH * 2 + RUNWAY_LENGTH; bz++) {
                world.setBlock(bx, RUNWAY_Y - 1, bz, Block.STONE.id);
                for (int by = RUNWAY_Y; by <= RUNWAY_Y + RUNWAY_CLEARANCE; by++) {
                    world.setBlock(bx, by, bz, 0);
                }
            }
        }
        player.networkHandler.teleport(x, RUNWAY_Y, z, 0.0F, 0.0F);
    }

    private static void fail(String reason) {
        finished = true;
        SmokeChecks.LOGGER.error("LARPCRAFT-MULTIPLAYER-SMOKE: SERVER FAIL {}", reason);
        // MinecraftServer's ordinary shutdown path unconditionally exits zero; preserve smoke failure status.
        Runtime.getRuntime().halt(1);
    }
}
