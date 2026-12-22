package com.firstbober.larpcraft.smoke.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.GameMode;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.Command;
import net.minecraft.server.command.ServerCommandHandler;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dedicated-server companion to the creative client scenario. */
@Environment(EnvType.SERVER)
public final class CreativeMultiplayerServerSmoke {
    private static final long TIMEOUT_MS = 150_000L;
    private static final int FORGED_SETTLE_TICKS = 8;
    private static final int RUNWAY_Y = 100;
    private static final int RUNWAY_HALF_WIDTH = 2;

    private enum Phase {
        WAIT_FOR_JOIN, WAIT_FOR_CREATIVE, WAIT_FOR_FLIGHT, WAIT_FOR_LANDING, WAIT_FOR_INVENTORY, WAIT_FOR_PICK,
        WAIT_FOR_SURVIVAL, WAIT_FOR_FORGED_REQUESTS, WAIT_FOR_DISCONNECT, DONE
    }

    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static final List<String> FAILURES = new ArrayList<>();
    private static Phase phase = Phase.WAIT_FOR_JOIN;
    private static ServerCommandHandler commandHandler;
    private static long deadline;
    private static int phaseTicks;
    private static int targetX;
    private static int targetY;
    private static int targetZ;
    private static double liftX;
    private static double liftZ;
    private static boolean lifted;
    private static boolean done;

    private CreativeMultiplayerServerSmoke() {
    }

    /** The server mixin exposes MinecraftServer's private command handler without widening a game field. */
    public static void setCommandHandler(ServerCommandHandler handler) {
        commandHandler = handler;
    }

    /** True after the scenario's server verdict; the live connection may then finish the creative phase. */
    public static boolean serverDone() {
        return done;
    }

    /** Runs only from the dedicated-server dispatcher. */
    public static void serverTick(MinecraftServer server) {
        if (phase == Phase.DONE) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;
        if (System.currentTimeMillis() > deadline) {
            failServer("timed out in " + phase);
            return;
        }

        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (phase == Phase.WAIT_FOR_DISCONNECT) {
            if (player == null) {
                phase = Phase.DONE;
                server.stop();
            } else if (System.currentTimeMillis() > deadline) {
                failServer("client stayed connected after the creative verdict");
            }
            return;
        }
        if (player == null) {
            if (phase != Phase.WAIT_FOR_JOIN) failServer("client disconnected in " + phase);
            return;
        }
        phaseTicks++;
        switch (phase) {
            case WAIT_FOR_JOIN -> prepare(server, player);
            case WAIT_FOR_CREATIVE -> waitForCreative(player);
            case WAIT_FOR_FLIGHT -> waitForFlight(player);
            case WAIT_FOR_LANDING -> waitForLanding(player);
            case WAIT_FOR_INVENTORY -> waitForInventory(player);
            case WAIT_FOR_PICK -> waitForPick(server, player);
            case WAIT_FOR_SURVIVAL -> waitForSurvival(player);
            case WAIT_FOR_FORGED_REQUESTS -> waitForForgedRequests(player);
            default -> {
            }
        }
    }

    private static void prepare(MinecraftServer server, ServerPlayerEntity player) {
        if (commandHandler == null) {
            failServer("the dispatcher did not expose the server command handler");
            return;
        }
        for (int slot = 0; slot < player.inventory.main.length; slot++) player.inventory.main[slot] = null;
        for (int slot = 0; slot < player.inventory.armor.length; slot++) player.inventory.armor[slot] = null;
        player.inventory.selectedSlot = 0;
        double x = MathHelper.floor(player.x) + 0.5;
        double z = MathHelper.floor(player.z) + 0.5;
        int centerX = MathHelper.floor(x);
        int centerZ = MathHelper.floor(z);
        for (int blockX = centerX - RUNWAY_HALF_WIDTH; blockX <= centerX + RUNWAY_HALF_WIDTH; blockX++) {
            for (int blockZ = centerZ - RUNWAY_HALF_WIDTH; blockZ <= centerZ + RUNWAY_HALF_WIDTH; blockZ++) {
                player.world.setBlock(blockX, RUNWAY_Y - 1, blockZ, Block.STONE.id, 0);
                for (int blockY = RUNWAY_Y; blockY <= RUNWAY_Y + 5; blockY++) {
                    player.world.setBlock(blockX, blockY, blockZ, 0);
                }
            }
        }
        targetX = centerX;
        targetY = RUNWAY_Y - 1;
        targetZ = centerZ;
        liftX = x;
        liftZ = z;
        lifted = false;
        player.world.setBlock(targetX, targetY, targetZ, Block.DIRT.id, 0);
        player.networkHandler.teleport(x, RUNWAY_Y, z, 0.0F, 0.0F);
        commandHandler.executeCommand(new Command("gamemode creative " + player.name, server));
        METRICS.put("joined", true);
        METRICS.put("platformY", RUNWAY_Y);
        METRICS.put("pickTarget", targetX + "," + targetY + "," + targetZ);
        phase = Phase.WAIT_FOR_CREATIVE;
        phaseTicks = 0;
    }

    private static void waitForCreative(ServerPlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (abilities.gameMode() != GameMode.CREATIVE) {
            checkPhaseTimeout("the gamemode command did not apply creative", 100);
            return;
        }
        boolean flags = abilities.mayFly() && abilities.instabuild() && abilities.invulnerable()
            && abilities.mayBuild() && !abilities.flying();
        METRICS.put("creativeFlags", flags);
        if (!flags) {
            failServer("creative mode did not set its server abilities");
            return;
        }
        phase = Phase.WAIT_FOR_FLIGHT;
        phaseTicks = 0;
    }

    /**
     * Flight only starts in the air (26.4.1: a second jump press), and landing ends it at once, so the
     * player is lifted for the client, which toggles while it falls.
     */
    private static void waitForFlight(ServerPlayerEntity player) {
        if (!lifted) {
            lifted = true;
            player.networkHandler.teleport(liftX, RUNWAY_Y + 3, liftZ, 0.0F, 0.0F);
            phaseTicks = 0;
            return;
        }
        if (Abilities.get(player).flying()) {
            METRICS.put("clientFlightAccepted", true);
            phase = Phase.WAIT_FOR_LANDING;
            phaseTicks = 0;
        } else {
            checkPhaseTimeout("the client's creative flight-toggle packet was not accepted", 100);
        }
    }

    private static void waitForLanding(ServerPlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (player.onGround && !abilities.flying()) {
            METRICS.put("landingEndedFlight", true);
            phase = Phase.WAIT_FOR_INVENTORY;
            phaseTicks = 0;
        } else if (!abilities.flying()) {
            failServer("flight ended before the player landed");
        } else {
            checkPhaseTimeout("the flying player never landed", 200);
        }
    }

    private static void waitForInventory(ServerPlayerEntity player) {
        ItemStack stack = player.inventory.main[0];
        if (stack != null && stack.itemId == Block.STONE.id && stack.count == 3) {
            METRICS.put("inventoryPacketStoneCount", stack.count);
            phase = Phase.WAIT_FOR_PICK;
            phaseTicks = 0;
        } else {
            checkPhaseTimeout("the creative inventory packet did not grant three stone in slot 0", 100);
        }
    }

    private static void waitForPick(MinecraftServer server, ServerPlayerEntity player) {
        ItemStack stack = player.inventory.main[0];
        if (stack != null && stack.itemId == Block.DIRT.id && stack.count == 1) {
            METRICS.put("pickPacketGrantedDirt", stack.count);
            if (commandHandler == null) {
                failServer("the server command handler disappeared before survival reset");
                return;
            }
            commandHandler.executeCommand(new Command("gamemode survival " + player.name, server));
            phase = Phase.WAIT_FOR_SURVIVAL;
            phaseTicks = 0;
        } else {
            checkPhaseTimeout("the reachable pick packet did not grant the block at the player's feet", 100);
        }
    }

    private static void waitForSurvival(ServerPlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (abilities.gameMode() != GameMode.SURVIVAL) {
            checkPhaseTimeout("the gamemode command did not restore survival", 100);
            return;
        }
        if (abilities.mayFly() || abilities.flying() || abilities.instabuild() || abilities.invulnerable()
            || !abilities.mayBuild()) {
            failServer("survival mode retained creative abilities");
            return;
        }
        METRICS.put("survivalFlagsCleared", true);
        phase = Phase.WAIT_FOR_FORGED_REQUESTS;
        phaseTicks = 0;
    }

    private static void waitForForgedRequests(ServerPlayerEntity player) {
        if (phaseTicks < FORGED_SETTLE_TICKS) return;
        Abilities abilities = Abilities.get(player);
        ItemStack stack = player.inventory.main[0];
        boolean unchanged = stack != null && stack.itemId == Block.DIRT.id && stack.count == 1;
        boolean flightRejected = !abilities.flying();
        METRICS.put("survivalFlightRejected", flightRejected);
        METRICS.put("survivalInventoryUnchanged", unchanged);
        if (!flightRejected || !unchanged) {
            failServer("a forged survival request changed authoritative abilities or inventory");
            return;
        }
        done = true;
        phase = Phase.WAIT_FOR_DISCONNECT;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        METRICS.put("forgedRequestsRejected", true);
        SmokeChecks.LOGGER.info("LARPCRAFT-CREATIVE-SMOKE: SERVER OK {}", METRICS);
    }

    private static void checkPhaseTimeout(String reason, int maxTicks) {
        if (phaseTicks > maxTicks) failServer(reason);
    }

    private static void failServer(String reason) {
        if (phase == Phase.DONE) return;
        FAILURES.add(reason);
        phase = Phase.DONE;
        done = true;
        SmokeChecks.LOGGER.error("LARPCRAFT-CREATIVE-SMOKE: SERVER FAIL {} metrics={}", FAILURES, METRICS);
        Runtime.getRuntime().halt(1);
    }
}
