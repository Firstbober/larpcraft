package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.GameMode;
import com.firstbober.larpcraft.creative.CreativePackets;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Client half of the localhost creative smoke; it also resumes on a connection left by hunger or sprint. */
@Environment(EnvType.CLIENT)
public final class CreativeMultiplayerClientSmoke {
    private static final String HOST = "127.0.0.1";
    private static final long TIMEOUT_MS = 120_000L;
    private static final int PHASE_TIMEOUT_TICKS = 100;
    private static final int INVENTORY_SETTLE_TICKS = 6;
    /**
     * The server's forged-request phase checks the settled state {@code FORGED_SETTLE_TICKS} after the
     * forged packets arrive; it runs in another process, so the connection stays open that long.
     */
    private static final int SERVER_SETTLE_TICKS = 20;

    private enum Phase {
        IDLE, WAIT_FOR_JOIN, WAIT_FOR_CREATIVE, WAIT_FOR_AIRBORNE, WAIT_FOR_FLIGHT, WAIT_FOR_LANDING,
        WAIT_FOR_SURVIVAL, WAIT_FOR_INVENTORY_SYNC, HOLD_FOR_SERVER_VERDICT, DONE
    }

    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int phaseTicks;
    private static int pickX;
    private static int pickY;
    private static int pickZ;

    private CreativeMultiplayerClientSmoke() {
    }

    /** Starts a new localhost connection, or takes over an already-connected hunger/sprint run. */
    public static void start(Minecraft client, int port) {
        METRICS.clear();
        phaseTicks = 0;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phase = Phase.WAIT_FOR_JOIN;
        ClientPlayerEntity player = client.player;
        if (player == null || !player.world.isRemote) {
            client.setScreen(new ConnectScreen(client, HOST, port));
        }
    }

    public static boolean started() {
        return phase != Phase.IDLE && phase != Phase.DONE;
    }

    /** Called once per client tick while this phase owns the connection. */
    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) {
            fail(client, "timed out in " + phase);
            return;
        }
        if (client.currentScreen instanceof DisconnectedScreen) {
            fail(client, "the connection was rejected or lost before the creative verdict");
            return;
        }

        ClientPlayerEntity player = client.player;
        if (phase == Phase.WAIT_FOR_JOIN) {
            if (player == null || !player.world.isRemote) return;
            player.releaseAllKeys();
            phase = Phase.WAIT_FOR_CREATIVE;
            phaseTicks = 0;
        }
        if (player == null) {
            fail(client, "the player disappeared during " + phase);
            return;
        }

        switch (phase) {
            case WAIT_FOR_CREATIVE -> waitForCreative(client, player);
            case WAIT_FOR_AIRBORNE -> waitForAirborne(client, player);
            case WAIT_FOR_FLIGHT -> waitForFlight(client, player);
            case WAIT_FOR_LANDING -> waitForLanding(client, player);
            case WAIT_FOR_SURVIVAL -> waitForSurvival(client, player);
            case WAIT_FOR_INVENTORY_SYNC -> waitForInventorySync(client, player);
            case HOLD_FOR_SERVER_VERDICT -> holdForServerVerdict(client);
            default -> {
            }
        }
    }

    private static void waitForCreative(Minecraft client, ClientPlayerEntity player) {
        if (client.currentScreen != null) return;
        Abilities abilities = Abilities.get(player);
        if (abilities.gameMode() != GameMode.CREATIVE) {
            if (++phaseTicks > PHASE_TIMEOUT_TICKS) fail(client, "the creative mode state packet did not arrive");
            return;
        }
        boolean flags = abilities.mayFly() && abilities.instabuild() && abilities.invulnerable()
            && abilities.mayBuild() && !abilities.flying();
        METRICS.put("creativeStatePacket", flags);
        if (!flags) {
            fail(client, "creative state packet omitted a privilege or started flying");
            return;
        }
        phase = Phase.WAIT_FOR_AIRBORNE;
        phaseTicks = 0;
    }

    /** Flight starts in the air: the server lifts the player, and the toggle is sent while the player falls. */
    private static void waitForAirborne(Minecraft client, ClientPlayerEntity player) {
        if (player.onGround) {
            if (++phaseTicks > PHASE_TIMEOUT_TICKS) fail(client, "the server did not lift the player for the flight toggle");
            return;
        }
        CreativePackets.sendFlightToggle();
        METRICS.put("flightToggleSentInAir", true);
        phase = Phase.WAIT_FOR_FLIGHT;
        phaseTicks = 0;
    }

    private static void waitForFlight(Minecraft client, ClientPlayerEntity player) {
        if (Abilities.get(player).flying()) {
            METRICS.put("flightToggleAccepted", true);
            phase = Phase.WAIT_FOR_LANDING;
            phaseTicks = 0;
        } else if (++phaseTicks > 20) {
            fail(client, "the creative flight state packet did not turn flying on");
        }
    }

    /** Landing ends flight on the authority, and its state packet ends the prediction. */
    private static void waitForLanding(Minecraft client, ClientPlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (player.onGround && !abilities.flying()) {
            METRICS.put("landingEndedFlight", true);
            for (int slot = 0; slot < player.inventory.main.length; slot++) player.inventory.main[slot] = null;
            for (int slot = 0; slot < player.inventory.armor.length; slot++) player.inventory.armor[slot] = null;
            player.inventory.selectedSlot = 0;
            player.inventory.main[0] = new ItemStack(Block.STONE.id, 3, 0);
            CreativePackets.sendInventory(player.inventory);
            phase = Phase.WAIT_FOR_SURVIVAL;
            phaseTicks = -INVENTORY_SETTLE_TICKS;
        } else if (!abilities.flying()) {
            fail(client, "flight ended before the player landed");
        } else if (++phaseTicks > 2 * PHASE_TIMEOUT_TICKS) {
            fail(client, "the flying player never landed");
        }
    }

    private static void waitForSurvival(Minecraft client, ClientPlayerEntity player) {
        if (phaseTicks < 0) {
            phaseTicks++;
            if (phaseTicks == 0) {
                // Entity#y is the eye position in Beta: the block under the player is below the bounding box's floor.
                pickX = (int) Math.floor(player.x);
                pickY = (int) Math.floor(player.boundingBox.minY) - 1;
                pickZ = (int) Math.floor(player.z);
                CreativePackets.sendPickBlock(pickX, pickY, pickZ);
                METRICS.put("pickTarget", pickX + "," + pickY + "," + pickZ);
            }
            return;
        }
        Abilities abilities = Abilities.get(player);
        if (abilities.gameMode() != GameMode.SURVIVAL) {
            if (++phaseTicks > PHASE_TIMEOUT_TICKS) fail(client, "the survival mode state packet did not arrive");
            return;
        }
        if (abilities.mayFly() || abilities.flying() || abilities.instabuild() || abilities.invulnerable()
            || !abilities.mayBuild()) {
            fail(client, "the survival state packet retained creative abilities");
            return;
        }
        METRICS.put("survivalStatePacket", true);
        player.inventory.main[0] = new ItemStack(Item.EGG, 2);
        CreativePackets.sendFlightToggle();
        CreativePackets.sendInventory(player.inventory);
        phase = Phase.WAIT_FOR_INVENTORY_SYNC;
        phaseTicks = 0;
    }

    private static void waitForInventorySync(Minecraft client, ClientPlayerEntity player) {
        ItemStack restored = player.inventory.main[0];
        boolean flightRejected = !Abilities.get(player).flying();
        if (restored != null && restored.itemId == Block.DIRT.id && restored.count == 1 && flightRejected) {
            METRICS.put("serverRestoredPickedInventory", true);
            METRICS.put("forgedFlightRejected", true);
            METRICS.put("restoredSlot0", restored.itemId + "x" + restored.count);
            phase = Phase.HOLD_FOR_SERVER_VERDICT;
            phaseTicks = 0;
            return;
        }
        if (++phaseTicks > PHASE_TIMEOUT_TICKS) {
            fail(client, "survival forged requests were not corrected; slot0=" + describe(restored)
                + ", flying=" + Abilities.get(player).flying());
        }
    }

    /** Keeps the connection up until the server's own forged-request checks have had time to settle. */
    private static void holdForServerVerdict(Minecraft client) {
        if (++phaseTicks >= SERVER_SETTLE_TICKS) finish(client);
    }

    private static String describe(ItemStack stack) {
        return stack == null ? "empty" : stack.itemId + "x" + stack.count;
    }

    private static void finish(Minecraft client) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.info("LARPCRAFT-CREATIVE-SMOKE: CLIENT OK {}", METRICS);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(0);
    }

    private static void fail(Minecraft client, String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-CREATIVE-SMOKE: CLIENT FAIL {} metrics={}", reason, METRICS);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(1);
    }
}
