package com.firstbober.larpcraft.smoke.hunger;

import com.firstbober.larpcraft.core.FoodProperties;
import com.firstbober.larpcraft.hunger.Eating;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server half of the localhost multiplayer hunger smoke. The dedicated server sets the joined player's food to a distinctive value
 * and holds an apple for it; the client waits for that value to arrive, uses the apple the way vanilla's right
 * click does, and both sides observe the authoritative completion. Each side prints its own verdict; the
 * sprint companion takes the same connection next, then creative if selected.
 */
public final class HungerMultiplayerServerSmoke {
    private static final long SERVER_TIMEOUT_MS = 150_000L;
    /** Easy keeps every regeneration away from the held values; the world's own difficulty is restored after. */
    private static final int QUIET_DIFFICULTY = 1;
    private static final int SERVER_FOOD = 14;
    private static final float SERVER_SATURATION = 3.0F;
    private static final float TOLERANCE = 1.0E-4F;

    private enum ServerPhase { WAIT_FOR_JOIN, WAIT_FOR_COMPLETION, WAIT_FOR_DISCONNECT }

    private static final Map<String, Object> SERVER_METRICS = new LinkedHashMap<>();
    private static ServerPhase serverPhase = ServerPhase.WAIT_FOR_JOIN;
    private static long serverDeadline;
    private static World serverWorld;
    private static int serverDifficulty;
    private static int expectedFood;
    private static float expectedSaturation;
    private static boolean eatingSeen;
    private static int restarts;
    private static boolean serverDone;

    private HungerMultiplayerServerSmoke() {
    }

    /** True once the server-side verdict has been printed and the connection may serve the sprint smoke. */
    public static boolean serverDone() {
        return serverDone;
    }

    /**
     * Called at the end of each dedicated-server tick for the multiplayer smoke, once the hunger jar has
     * initialized. Nothing happens before a real client has joined.
     */
    public static void serverTick(MinecraftServer server) {
        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (serverPhase == ServerPhase.WAIT_FOR_DISCONNECT) {
            // The client leaves on its own verdict; stopping earlier would race its exit status.
            if (player == null) {
                server.stop();
            } else if (System.currentTimeMillis() > serverDeadline) {
                failServer("the client stayed connected after the hunger verdict");
            }
            return;
        }
        if (serverDeadline == 0L) serverDeadline = System.currentTimeMillis() + SERVER_TIMEOUT_MS;
        if (serverPhase == ServerPhase.WAIT_FOR_JOIN) {
            if (player == null) {
                checkServerDeadline();
                return;
            }
            prepare(player);
            serverPhase = ServerPhase.WAIT_FOR_COMPLETION;
            return;
        }
        if (player == null) {
            failServer("the client disconnected before the server finished the apple");
            return;
        }
        // A world ticking in Peaceful would raise the food before the client's use arrives.
        serverWorld.difficulty = QUIET_DIFFICULTY;
        HungerState state = HungerState.get(player);
        boolean eating = Eating.isEating(player);
        if (eating) {
            if (!eatingSeen) {
                eatingSeen = true;
                SERVER_METRICS.put("serverEatingStarted", true);
            }
        } else if (eatingSeen) {
            // A use cancelled before it completed counts once; the client's held button starts the next.
            eatingSeen = false;
            SERVER_METRICS.put("serverEatingRestarts", ++restarts);
        }
        if (!eating && state.food == expectedFood) {
            verifyCompletion(player, state);
            return;
        }
        checkServerDeadline();
    }

    /** Holds the food for the joined player; the inventory sync carries it to the client's hand. */
    private static void prepare(ServerPlayerEntity player) {
        serverWorld = player.world;
        serverDifficulty = serverWorld.difficulty;
        serverWorld.difficulty = QUIET_DIFFICULTY;
        Eating.cancel(player);
        player.inventory.selectedSlot = 0;
        player.inventory.main[0] = new ItemStack(Item.APPLE, 1);
        FoodProperties properties = FoodProperties.get(player.getHand());
        if (properties == null) {
            failServer("the apple has no food properties on the server");
            return;
        }
        HungerState state = HungerState.get(player);
        state.food = SERVER_FOOD;
        state.saturation = SERVER_SATURATION;
        state.exhaustion = 0.0F;
        state.tickTimer = 0;
        expectedFood = Math.min(20, SERVER_FOOD + properties.nutrition());
        expectedSaturation = Math.min((float) expectedFood, SERVER_SATURATION + properties.saturation());
        SERVER_METRICS.put("joined", true);
        SERVER_METRICS.put("startFood", SERVER_FOOD);
        SERVER_METRICS.put("startSaturation", SERVER_SATURATION);
        SERVER_METRICS.put("appleNutrition", properties.nutrition());
    }

    /** The client never reports completion: only the server's own food, saturation and stack count are evidence. */
    private static void verifyCompletion(ServerPlayerEntity player, HungerState state) {
        ItemStack held = player.getHand();
        boolean consumed = held == null || held.count <= 0;
        boolean saturated = Math.abs(state.saturation - expectedSaturation) < TOLERANCE;
        SERVER_METRICS.put("foodAfterEating", state.food);
        SERVER_METRICS.put("saturationAfterEating", state.saturation);
        SERVER_METRICS.put("appleConsumed", consumed);
        serverWorld.difficulty = serverDifficulty;
        if (!consumed || !saturated) {
            failServer("the server's completion left " + (consumed ? "an empty hand" : "an apple in hand")
                + " and saturation " + state.saturation + ", expected the apple consumed and " + expectedSaturation);
            return;
        }
        serverDone = true;
        serverPhase = ServerPhase.WAIT_FOR_DISCONNECT;
        serverDeadline = System.currentTimeMillis() + SERVER_TIMEOUT_MS;
        SmokeChecks.LOGGER.info("LARPCRAFT-HUNGER-SMOKE: SERVER OK {}", SERVER_METRICS);
    }

    private static void checkServerDeadline() {
        if (System.currentTimeMillis() > serverDeadline) {
            failServer("timed out in " + serverPhase + " with metrics " + SERVER_METRICS);
        }
    }

    private static void failServer(String reason) {
        serverDone = true;
        serverPhase = ServerPhase.WAIT_FOR_DISCONNECT;
        SmokeChecks.LOGGER.error("LARPCRAFT-HUNGER-SMOKE: SERVER FAIL {} metrics={}", reason, SERVER_METRICS);
        // MinecraftServer's ordinary shutdown path unconditionally exits zero; preserve smoke failure status.
        Runtime.getRuntime().halt(1);
    }
}
