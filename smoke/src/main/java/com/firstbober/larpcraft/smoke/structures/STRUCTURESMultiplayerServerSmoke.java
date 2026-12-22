package com.firstbober.larpcraft.smoke.structures;

import com.firstbober.larpcraft.structures.StructureFixture;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dedicated-server fixture and loopback companion. The digest compared in the loopback is the one taken at
 * warm-up, before any player joined or the world ticked: the generated chunk, as the client generates it
 * alone. A second snapshot at the teleport records what physics had changed by then.
 */
@Environment(EnvType.SERVER)
public final class STRUCTURESMultiplayerServerSmoke {
    public static final String DIGEST_PREFIX = "LARPCRAFT-DIGEST ";
    private static final long TIMEOUT_MS = 240_000L;
    private static long deadline;
    private static boolean sent;
    private static boolean done;
    private static String generated;
    private static String clientDigest;

    private STRUCTURESMultiplayerServerSmoke() { }

    /** Warm-up checks for headless runs. Run on seed 0; a core-only run supplies the absent-JAR digest baseline. */
    public static List<String> serverChecks(MinecraftServer server) {
        World world = server.getWorld(0);
        List<String> failures = new ArrayList<>();
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("seed", world.getSeed());
        if (world.getSeed() != StructureFixture.SEED) {
            failures.add("seed " + world.getSeed() + " is not fixture seed 0 for " + StructureSmoke.MINE);
        } else if (!Features.isEnabled("larpcraft-blocks") || !Features.isEnabled("larpcraft-structures")) {
            failures.addAll(StructureSmoke.checkAbsent(world, metrics));
            metrics.put("active", false);
        } else {
            StructureSmoke.checkMine(world, failures, metrics);
            var village = StructureSmoke.findVillage(world);
            String villageDigest = "";
            if (village == null) failures.add("no village with a blacksmith near candidate " + StructureSmoke.VILLAGE);
            else {
                StructureSmoke.checkVillage(world, village, failures, metrics);
                villageDigest = " " + StructureSmoke.structureDigest(world, StructureSmoke.siteOf(village));
            }
            generated = StructureSmoke.structureDigest(world, StructureSmoke.MINE) + villageDigest;
            metrics.put("mineDigest", StructureSmoke.snapshot(world, StructureSmoke.MINE));
            metrics.put("structureDigest", generated);
        }
        if (failures.isEmpty()) SmokeChecks.LOGGER.info("LARPCRAFT-STRUCTURES-SERVER: OK {}", metrics);
        else SmokeChecks.LOGGER.error("LARPCRAFT-STRUCTURES-SERVER: FAIL {} metrics={}", failures, metrics);
        return failures;
    }

    public static void clientDigest(String digest) {
        clientDigest = digest;
    }

    public static void serverTick(MinecraftServer server) {
        try {
            serverTickChecked(server);
        } catch (Throwable error) {
            fail("server tick threw " + error);
        }
    }

    private static void serverTickChecked(MinecraftServer server) {
        if (done) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;
        if (System.currentTimeMillis() > deadline) { fail("timed out " + (sent ? "waiting for client verdict" : "waiting for client join")); return; }
        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (sent) {
            // The client inspects its received copy and leaves; until then the server has nothing to decide.
            if (player != null) return;
            compare(server);
            return;
        }
        var site = StructureSmoke.MINE;
        World world = server.getWorld(0);
        if (world.getSeed() != StructureFixture.SEED) { fail("expected fresh level-seed=0, got " + world.getSeed()); return; }
        if (player == null) return;
        StructureSmoke.loadSite(world, site);
        if (!StructureSmoke.hasMineSupport(world, site)) { fail("server mineshaft did not decorate; include blocks"); return; }
        var spawn = world.getSpawnPos();
        if (Math.max(Math.abs(site.centerX() - spawn.x), Math.abs(site.centerZ() - spawn.z)) < 17) {
            fail("fixture too close to spawn " + spawn.x + "," + spawn.z);
            return;
        }
        int y = world.getTopY((int) Math.floor(site.centerX()), (int) Math.floor(site.centerZ())) + 2;
        String atTeleport = StructureSmoke.snapshot(world, site);
        player.networkHandler.teleport(site.centerX(), y, site.centerZ(), 0.0F, 0.0F);
        SmokeChecks.LOGGER.info("LARPCRAFT-STRUCTURES-LOOPBACK: server teleported {{chunk={},atTeleport={}}}", site, atTeleport);
        sent = true;
    }

    /** Compares the client's singleplayer generation with this server's; both are pre-tick snapshots. */
    private static boolean compare(MinecraftServer server) {
        if (clientDigest == null) { fail("client left before sending its generated digest"); return false; }
        boolean match = generated.equals(clientDigest);
        if (match) SmokeChecks.LOGGER.info("LARPCRAFT-STRUCTURES-MULTIPLAYER: SERVER OK {{chunk={},generated={},client={}}}", StructureSmoke.MINE, generated, clientDigest);
        else SmokeChecks.LOGGER.error("LARPCRAFT-STRUCTURES-MULTIPLAYER: SERVER FAIL {{reason=generated structure cells differ,chunk={},server={},client={}}}", StructureSmoke.MINE, generated, clientDigest);
        done = true;
        server.stop();
        return true;
    }

    private static void fail(String reason) {
        done = true;
        SmokeChecks.LOGGER.error("LARPCRAFT-STRUCTURES-MULTIPLAYER: FAIL {{reason={},chunk={}}}", reason, StructureSmoke.MINE);
        Runtime.getRuntime().halt(1);
    }
}
