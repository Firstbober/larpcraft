package com.firstbober.larpcraft.smoke.biomes;

import com.firstbober.larpcraft.biomes.BiomeFixture;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Client half of the biome loopback: after joining, resolves every recorded column on the client's own seed
 * and prints the same {@code biomes=} string the server prints. Biomes are never sent, so two equal strings
 * mean both sides derived the same answer from the seed alone.
 */
@Environment(EnvType.CLIENT)
public final class BIOMESMultiplayerClientSmoke {
    private static final long TIMEOUT_MS = 120_000L;
    private enum Phase { IDLE, JOIN, CHECK, DONE }
    private static Phase phase = Phase.IDLE;
    private static long deadline;

    private BIOMESMultiplayerClientSmoke() {
    }

    public static void start(Minecraft client, int port) {
        phase = Phase.JOIN;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        ClientPlayerEntity player = client.player;
        if (player == null || !player.world.isRemote) client.setScreen(new ConnectScreen(client, "127.0.0.1", port));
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
            fail(client, "connection lost in " + phase);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;
        if (!player.world.isRemote) return;
        phase = Phase.CHECK;
        World world = client.world;
        List<String> failures = new ArrayList<>(BIOMESContentChecks.failures());
        failures.addAll(BIOMESContentChecks.biomeFailures(world));
        String biomes = BIOMESContentChecks.resolvedBiomes(world);
        if (!failures.isEmpty()) {
            fail(client, failures + " biomes=" + biomes);
            return;
        }
        if (world.getSeed() != BiomeFixture.SEED) {
            fail(client, "the client learned seed " + world.getSeed() + " instead of the fixture seed " + BiomeFixture.SEED);
            return;
        }
        phase = Phase.DONE;
        SmokeChecks.LOGGER.info("LARPCRAFT-BIOMES-MULTIPLAYER: CLIENT OK {biomes={},seed={}}", biomes, world.getSeed());
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(0);
    }

    private static void fail(Minecraft client, String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-BIOMES-MULTIPLAYER: CLIENT FAIL {reason={}}", reason);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(1);
    }
}
