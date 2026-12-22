package com.firstbober.larpcraft.smoke.mobs;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.entity.CaveSpiderEntity;
import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import com.firstbober.larpcraft.mobs.entity.EndermanEntity;
import com.firstbober.larpcraft.mobs.entity.SilverfishEntity;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dedicated-server half of mobs loopback: tracked entities, spawn state and the pearl teleport. */
@Environment(EnvType.SERVER)
public final class MOBSMultiplayerServerSmoke {
    /** Longer than the client's deadline, which starts later: the client must report its reason first. */
    private static final long TIMEOUT_MS = 300_000L;
    private static final int RUNWAY_Y = 100;
    private static final int TRACK_SETTLE_TICKS = 20;
    private static final int TELEPORT_SETTLE_TICKS = 200;
    private static final int CAGE_RADIUS = 2;
    private static final int CAGE_TOP = 5;

    private enum Phase {JOIN, WAIT_POSITION, TRACK, WAIT_TELEPORT, DISCONNECT, DONE}

    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static Phase phase = Phase.JOIN;
    private static long deadline;
    private static int phaseTicks;
    private static int baseX;
    private static int baseZ;
    private static boolean teleportAccepted;
    private static String endermanId;
    private static String caveSpiderId;
    private static String silverfishId;

    private MOBSMultiplayerServerSmoke() {
    }

    public static boolean serverDone() {
        return phase == Phase.DONE;
    }

    public static void serverTick(MinecraftServer server) {
        if (phase == Phase.DONE) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;
        if (System.currentTimeMillis() > deadline) {
            fail(server, "timed out in " + phase);
            return;
        }

        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (player == null) {
            if (phase == Phase.DISCONNECT && teleportAccepted) pass(server);
            else if (phase != Phase.JOIN) fail(server, "client disconnected in " + phase);
            return;
        }

        phaseTicks++;
        switch (phase) {
            case JOIN -> prepare(player);
            case WAIT_POSITION -> {
                if (Math.abs(player.x - (baseX + 0.5)) < 0.1 && Math.abs(player.z - (baseZ + 0.5)) < 0.1) {
                    if (spawnMobs(server, player)) {
                        phase = Phase.TRACK;
                        phaseTicks = 0;
                    }
                } else if (phaseTicks > 100) {
                    fail(server, "client did not arrive at the fixture: " + player.x + "," + player.z);
                }
            }
            case TRACK -> {
                if (phaseTicks >= TRACK_SETTLE_TICKS) {
                    EnderPearlEntity pearl = new EnderPearlEntity(player.world, player);
                    if (!player.world.spawnEntity(pearl)) {
                        fail(server, "server refused the thrown pearl");
                        return;
                    }
                    METRICS.put("pearlEntityId", EntityRegistry.getId(pearl));
                    phase = Phase.WAIT_TELEPORT;
                    phaseTicks = 0;
                }
            }
            case WAIT_TELEPORT -> {
                if (player.z > baseZ + 10.0) {
                    teleportAccepted = true;
                    METRICS.put("teleportPosition", player.x + "," + player.y + "," + player.z);
                    phase = Phase.DISCONNECT;
                    phaseTicks = 0;
                } else if (phaseTicks > TELEPORT_SETTLE_TICKS) {
                    fail(server, "pearl teleport did not reach the server player; z=" + player.z);
                }
            }
            case DISCONNECT -> {
                if (phaseTicks > TELEPORT_SETTLE_TICKS) fail(server, "client did not finish after its accepted teleport");
            }
            case DONE -> {
            }
        }
    }

    private static int savedDifficulty;

    private static void prepare(ServerPlayerEntity player) {
        World world = player.world;
        // The smoke server disables monsters, which Beta stores as difficulty 0; that removes every monster
        // on its first tick. The scenario spawns its own and needs them to stay: easy, natural spawning off.
        savedDifficulty = world.difficulty;
        world.difficulty = 1;
        baseX = world.getSpawnPos().x + 32;
        baseZ = world.getSpawnPos().z;
        buildRunway(world);
        buildCage(world, baseX + 5, baseZ + 20);
        buildCage(world, baseX + 15, baseZ + 20);
        buildCage(world, baseX + 25, baseZ + 20);
        player.health = 1000;
        player.networkHandler.teleport(baseX + 0.5, RUNWAY_Y, baseZ + 0.5, 0.0F, 0.0F);
        METRICS.put("site", baseX + "," + RUNWAY_Y + "," + baseZ);
        phase = Phase.WAIT_POSITION;
        phaseTicks = 0;
    }

    private static boolean spawnMobs(MinecraftServer server, ServerPlayerEntity player) {
        List<String> contentFailures = MOBSContentChecks.failures();
        if (!contentFailures.isEmpty()) {
            fail(server, "content checks: " + contentFailures);
            return false;
        }

        World world = player.world;
        EndermanEntity enderman = create(server, world, "enderman", EndermanEntity.class,
            baseX + 5.5, RUNWAY_Y, baseZ + 20.5);
        CaveSpiderEntity spider = create(server, world, "cave_spider", CaveSpiderEntity.class,
            baseX + 15.5, RUNWAY_Y, baseZ + 20.5);
        SilverfishEntity silverfish = create(server, world, "silverfish", SilverfishEntity.class,
            baseX + 25.5, RUNWAY_Y, baseZ + 20.5);
        if (enderman == null || spider == null || silverfish == null) return false;

        enderman.setCarriedBlock(Block.DIRT.id);
        enderman.setTarget(silverfish);
        if (!world.spawnEntity(silverfish) || !world.spawnEntity(spider) || !world.spawnEntity(enderman)) {
            fail(player.server, "world refused a registry-created mob");
            return false;
        }
        endermanId = EntityRegistry.getId(enderman);
        caveSpiderId = EntityRegistry.getId(spider);
        silverfishId = EntityRegistry.getId(silverfish);
        METRICS.put("endermanId", endermanId);
        METRICS.put("caveSpiderId", caveSpiderId);
        METRICS.put("silverfishId", silverfishId);
        METRICS.put("endermanCreepyAtSpawn", enderman.isCreepy());
        METRICS.put("endermanCarriedAtSpawn", enderman.getCarriedBlock());
        return true;
    }

    private static <T extends Entity> T create(MinecraftServer server, World world, String path, Class<T> type, double x, double y, double z) {
        String identifier = MobsFeature.MOD_ID + ":" + path;
        Entity entity = EntityRegistry.create(identifier, world);
        if (entity == null || !type.isInstance(entity)) {
            fail(server, "EntityRegistry did not create " + identifier + " as " + type.getSimpleName());
            return null;
        }
        String actual = EntityRegistry.getId(entity);
        if (!identifier.equals(actual)) {
            fail(server, identifier + " resolved back to " + actual);
            return null;
        }
        entity.setPosition(x, y, z);
        return type.cast(entity);
    }

    private static void buildRunway(World world) {
        for (int x = baseX - 4; x <= baseX + 8; x++) {
            for (int z = baseZ - 3; z <= baseZ + 38; z++) {
                world.setBlock(x, RUNWAY_Y - 1, z, Block.STONE.id);
                for (int y = RUNWAY_Y; y <= RUNWAY_Y + 5; y++) {
                    world.setBlock(x, y, z, z == baseZ + 38 ? Block.STONE.id : 0);
                }
            }
        }
    }

    private static void buildCage(World world, int centerX, int centerZ) {
        for (int x = centerX - CAGE_RADIUS; x <= centerX + CAGE_RADIUS; x++) {
            for (int z = centerZ - CAGE_RADIUS; z <= centerZ + CAGE_RADIUS; z++) {
                world.setBlock(x, RUNWAY_Y - 1, z, Block.BEDROCK.id);
                world.setBlock(x, RUNWAY_Y + CAGE_TOP, z, Block.BEDROCK.id);
                if (Math.abs(x - centerX) != CAGE_RADIUS && Math.abs(z - centerZ) != CAGE_RADIUS) continue;
                for (int y = RUNWAY_Y; y < RUNWAY_Y + CAGE_TOP; y++) world.setBlock(x, y, z, Block.BEDROCK.id);
            }
        }
    }

    private static void pass(MinecraftServer server) {
        phase = Phase.DONE;
        if (!server.playerManager.players.isEmpty()) server.getWorld(0).difficulty = savedDifficulty;
        METRICS.put("teleportAccepted", teleportAccepted);
        METRICS.put("entities", List.of(endermanId, caveSpiderId, silverfishId));
        SmokeChecks.LOGGER.info("LARPCRAFT-MOBS-MULTIPLAYER: SERVER OK {}", METRICS);
        server.stop();
    }

    private static void fail(MinecraftServer server, String reason) {
        phase = Phase.DONE;
        if (server != null) server.getWorld(0).difficulty = savedDifficulty;
        SmokeChecks.LOGGER.error("LARPCRAFT-MOBS-MULTIPLAYER: SERVER FAIL {reason={},metrics={}}", reason, METRICS);
        if (server != null) server.stop();
        Runtime.getRuntime().halt(1);
    }
}
