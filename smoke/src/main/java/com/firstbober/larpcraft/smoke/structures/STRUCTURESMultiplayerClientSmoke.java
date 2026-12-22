package com.firstbober.larpcraft.smoke.structures;

import com.firstbober.larpcraft.structures.StructureFixture;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.SmokeWorld;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.world.World;

/** Compares a locally decorated fixture chunk with the same chunk received from a real dedicated server. */
@Environment(EnvType.CLIENT)
public final class STRUCTURESMultiplayerClientSmoke {
    private static final long TIMEOUT_MS = 120_000L;
    private enum Phase { IDLE, SINGLEPLAYER, JOIN, DONE }
    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int port;
    private static String local;
    private static String received;
    private static boolean digestSent;

    private STRUCTURESMultiplayerClientSmoke() { }

    public static boolean started() { return phase == Phase.SINGLEPLAYER || phase == Phase.JOIN; }

    public static void start(Minecraft client, int serverPort) {
        port = serverPort;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phase = Phase.SINGLEPLAYER;
        digestSent = false;
        SmokeWorld.startSingleplayer(client, "larpcraft-structures-baseline", "Structures Loopback Baseline", StructureFixture.SEED);
    }

    public static void tick(Minecraft client) {
        try {
            tickChecked(client);
        } catch (Throwable error) {
            finish("tick threw " + error);
        }
    }

    private static void tickChecked(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) { finish("timeout in " + phase); return; }
        if (client.currentScreen instanceof DisconnectedScreen) { finish("connection lost in " + phase); return; }
        World world = client.world;
        if (world == null || client.player == null) return;
        var site = StructureSmoke.MINE;
        if (phase == Phase.SINGLEPLAYER) {
            STRUCTURESGameplaySmoke.centerCache(world, site);
            StructureSmoke.loadSite(world, site);
            if (!StructureSmoke.hasMineSupport(world, site)) { finish("local mineshaft did not decorate"); return; }
            var village = StructureSmoke.findVillage(world);
            if (village == null) { finish("local village not found near " + StructureSmoke.VILLAGE); return; }
            StructureSmoke.loadSite(world, StructureSmoke.siteOf(village));
            local = StructureSmoke.structureDigest(world, site) + " " + StructureSmoke.structureDigest(world, StructureSmoke.siteOf(village));
            phase = Phase.JOIN;
            client.setScreen(new ConnectScreen(client, "127.0.0.1", port));
            return;
        }
        if (!world.isRemote) return;
        var player = client.player;
        player.releaseAllKeys();
        if (!digestSent) {
            client.getNetworkHandler().sendPacket(new net.minecraft.network.packet.play.ChatMessagePacket(STRUCTURESMultiplayerServerSmoke.DIGEST_PREFIX + local));
            digestSent = true;
        }
        // Beta's teleport packet does not agree on the feet/eye y coordinate. Only x and z are meaningful.
        if (Math.abs(player.x - site.centerX()) > 0.01 || Math.abs(player.z - site.centerZ()) > 0.01
            || !world.getChunkSource().isChunkLoaded(site.x(), site.z()) || !StructureSmoke.hasMineSupport(world, site)) return;
        // The copy arrives after the server's fluids settled; the generated state is compared by the server.
        received = StructureSmoke.snapshot(world, site);
        finish(null);
    }

    private static void finish(String reason) {
        phase = Phase.DONE;
        if (reason == null) {
            SmokeChecks.LOGGER.info("LARPCRAFT-STRUCTURES-MULTIPLAYER: CLIENT OK {{chunk={},local={},received={}}}", StructureSmoke.MINE, local, received);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-STRUCTURES-MULTIPLAYER: FAIL {{reason={},chunk={},local={},received={}}}", reason, StructureSmoke.MINE, local, received);
        }
        System.exit(reason == null ? 0 : 1);
    }
}
