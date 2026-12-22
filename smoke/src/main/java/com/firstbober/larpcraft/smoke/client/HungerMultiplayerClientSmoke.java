package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodProperties;
import com.firstbober.larpcraft.hunger.Eating;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.hunger.client.HungerClient;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Client half of the localhost multiplayer hunger smoke; it hands the open connection to sprint, then creative. */
public final class HungerMultiplayerClientSmoke {
    private static final String HOST = "127.0.0.1";
    private static final long TIMEOUT_MS = 120_000L;
    /** Vanilla repeats a held right click at most every five ticks. */
    private static final int USE_REPEAT_TICKS = 5;
    /** The food level the server half sets for the joined player; the state packet must deliver it. */
    private static final int SERVER_FOOD = 14;

    private enum Phase { IDLE, WAIT_FOR_JOIN, WAIT_FOR_STATE, WAIT_FOR_COMPLETION, DONE }

    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int phaseTicks;
    private static int expectedFood;
    private static int usePackets;
    private static int localSprintThreshold = -1;
    private static int multiplayerPort;

    private HungerMultiplayerClientSmoke() {
    }

    public static void start(Minecraft client, int port) {
        METRICS.clear();
        multiplayerPort = port;
        phaseTicks = 0;
        expectedFood = 0;
        usePackets = 0;
        // Read before connecting: the server's synced value replaces the local one for the duration.
        localSprintThreshold = Features.isEnabled("larpcraft-sprint") ? MultiplayerSprintSmoke.localFoodThreshold() : -1;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phase = Phase.WAIT_FOR_JOIN;
        client.setScreen(new ConnectScreen(client, HOST, port));
    }

    public static boolean started() {
        return phase != Phase.IDLE && phase != Phase.DONE;
    }

    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) {
            fail(client, "timed out in " + phase);
            return;
        }
        if (client.currentScreen instanceof DisconnectedScreen) {
            fail(client, "the connection was rejected or lost before the hunger verdict");
            return;
        }
        ClientPlayerEntity player = client.player;
        if (phase == Phase.WAIT_FOR_JOIN) {
            // The local player of a server world is still a ClientPlayerEntity, on a remote world.
            if (player == null || !player.world.isRemote) return;
            phase = Phase.WAIT_FOR_STATE;
        }
        if (player == null) {
            fail(client, "the player disappeared during " + phase);
            return;
        }
        if (phase == Phase.WAIT_FOR_STATE) {
            waitForState(client, player);
        } else if (phase == Phase.WAIT_FOR_COMPLETION) {
            waitForCompletion(client, player);
        }
    }

    /** The state packet must deliver food 14 and the inventory sync the apple before the use begins. */
    private static void waitForState(Minecraft client, ClientPlayerEntity player) {
        // The terrain screen still owns the game right after joining.
        if (client.currentScreen != null) return;
        HungerState state = HungerState.get(player);
        ItemStack stack = player.getHand();
        if (state.food != SERVER_FOOD || stack == null || stack.itemId != Item.APPLE.id) return;
        FoodProperties properties = FoodProperties.get(stack);
        if (properties == null) {
            fail(client, "the synced apple has no food properties");
            return;
        }
        expectedFood = Math.min(20, SERVER_FOOD + properties.nutrition());
        METRICS.put("statePacketFood", state.food);
        METRICS.put("statePacketSaturation", state.saturation);
        player.inventory.selectedSlot = 0;
        HungerClient.syntheticUseHeld = true;
        useHeldApple(client, player);
        METRICS.put("clientPrediction", HungerClient.isLocalPlayerEating(player));
        phaseTicks = 0;
        phase = Phase.WAIT_FOR_COMPLETION;
    }

    private static void waitForCompletion(Minecraft client, ClientPlayerEntity player) {
        phaseTicks++;
        if (phaseTicks % USE_REPEAT_TICKS == 0) useHeldApple(client, player);
        HungerState state = HungerState.get(player);
        if (state.food != expectedFood) return;
        HungerClient.syntheticUseHeld = false;
        ItemStack held = player.getHand();
        METRICS.put("foodAfterEating", state.food);
        METRICS.put("saturationAfterEating", state.saturation);
        METRICS.put("heldAppleConsumed", held == null || held.count <= 0);
        phase = Phase.DONE;
        SmokeChecks.LOGGER.info("LARPCRAFT-HUNGER-SMOKE: CLIENT OK {}", METRICS);
        if (Features.isEnabled("larpcraft-sprint")) {
            MultiplayerSprintSmoke.resume(localSprintThreshold);
        } else if (Features.isEnabled("larpcraft-creative")) {
            CreativeMultiplayerClientSmoke.start(client, multiplayerPort);
        } else {
            System.exit(0);
        }
    }

    /**
     * Vanilla's right click on the held item: the multiplayer manager sends the use packet that the server's
     * {@code ItemStack#use} answers, then the local {@code use} starts the hand prediction. The server treats a
     * repeat during a use as the same use.
     */
    private static void useHeldApple(Minecraft client, ClientPlayerEntity player) {
        METRICS.put("vanillaUsePackets", ++usePackets);
        client.interactionManager.interactItem(player, client.world, player.getHand());
    }

    private static void fail(Minecraft client, String reason) {
        phase = Phase.DONE;
        HungerClient.syntheticUseHeld = false;
        SmokeChecks.LOGGER.error("LARPCRAFT-HUNGER-SMOKE: CLIENT FAIL {} metrics={}", reason, METRICS);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(1);
    }
}
