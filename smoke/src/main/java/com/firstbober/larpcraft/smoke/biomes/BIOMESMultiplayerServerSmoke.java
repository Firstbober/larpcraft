package com.firstbober.larpcraft.smoke.biomes;

import com.firstbober.larpcraft.biomes.BiomesFeature;
import com.firstbober.larpcraft.biomes.BiomeFixture;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.LightType;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.World;

import java.util.List;
import java.util.Random;

/**
 * Dedicated-server companion of the biome loopback: resolves every recorded column, generates the chunks the
 * recorded blocks live in, and exercises the mycelium block's random tick on a server world, which is the
 * side {@code onTick} runs on. The fixture is a lit dirt pad eight blocks beyond the other scenarios' runway.
 */
@Environment(EnvType.SERVER)
public final class BIOMESMultiplayerServerSmoke {
    /** Longer than the client's 120 s, which start about a minute later: the client must report its reason first. */
    private static final long TIMEOUT_MS = 240_000L;
    private static final int SITE_OFFSET = 40;
    private static final int FIXTURE_Y = 100;
    /** Random ticks a lit dirt neighbour is given to take the spread before the smoke fails. */
    private static final int SPREAD_TICKS = 100;
    /** Random ticks a covered block is given to die: the chance per tick is one in four. */
    private static final int DEATH_TICKS = 40;
    private static final Random SPREAD_RANDOM = new Random(1000L);
    /** Its first nextInt(4) is zero, exercising the covered-block death branch deterministically. */
    private static final Random DEATH_RANDOM = new Random(0x5DEECE66DL);
    private enum Phase { JOIN, SPREAD, DEATH, DISCONNECT, DONE }
    private static Phase phase = Phase.JOIN;
    private static long deadline;
    private static int phaseTicks;
    private static int baseX;
    private static int baseZ;
    private static int spreadTicks;
    private static ServerWorld activeWorld;
    private static String biomes = "unresolved";

    private BIOMESMultiplayerServerSmoke() {
    }

    public static void serverTick(MinecraftServer server) {
        if (phase == Phase.DONE) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + phase);
            return;
        }
        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (phase == Phase.DISCONNECT) {
            if (player == null) {
                phase = Phase.DONE;
                server.stop();
            }
            return;
        }
        if (phase == Phase.JOIN) {
            if (player == null) return;
            activeWorld = (ServerWorld) player.world;
            join(activeWorld);
            return;
        }
        ServerWorld world = activeWorld;
        if (world == null) return;
        phaseTicks++;
        switch (phase) {
            case SPREAD -> {
                if (world.getLightLevel(baseX, FIXTURE_Y + 1, baseZ) < 9) {
                    fail("the fixture at " + coords() + " is too dark to spread: light " + world.getLightLevel(baseX, FIXTURE_Y + 1, baseZ));
                    return;
                }
                BiomesFeature.mycelium.onTick(world, baseX, FIXTURE_Y, baseZ, SPREAD_RANDOM);
                if (spread(world)) {
                    cover(world);
                    next(Phase.DEATH);
                } else if (phaseTicks >= SPREAD_TICKS) {
                    fail("mycelium did not spread onto lit dirt in " + SPREAD_TICKS + " ticks at " + coords());
                }
            }
            case DEATH -> {
                BiomesFeature.mycelium.onTick(world, baseX, FIXTURE_Y, baseZ, DEATH_RANDOM);
                if (world.getBlockId(baseX, FIXTURE_Y, baseZ) == Block.DIRT.id) {
                    if (!dropsDirt()) {
                        fail("mycelium did not drop dirt at " + coords());
                        return;
                    }
                    SmokeChecks.LOGGER.info("LARPCRAFT-BIOMES-MULTIPLAYER: SERVER OK {biomes={},blocks=ok,ravine=ok,myceliumSpreadsAfterTicks={},myceliumDiesAfterTicks={},myceliumDrops=true,fixture={},seed={}}",
                        biomes, spreadTicks, phaseTicks, coords(), world.getSeed());
                    next(Phase.DISCONNECT);
                } else if (phaseTicks >= DEATH_TICKS) {
                    int above = world.getBlockId(baseX, FIXTURE_Y + 1, baseZ);
                    fail("covered mycelium was still mycelium after " + DEATH_TICKS + " ticks at " + coords()
                        + " (light=" + world.getLightLevel(baseX, FIXTURE_Y + 1, baseZ)
                        + ", above=" + above + ", opacity=" + Block.BLOCKS_LIGHT_OPACITY[above] + ")");
                }
            }
            default -> {
            }
        }
    }

    private static void join(ServerWorld world) {
        if (world.getSeed() != BiomeFixture.SEED) {
            fail("the server's seed " + world.getSeed() + " is not the fixture seed " + BiomeFixture.SEED + "; set level-seed in server.properties");
            return;
        }
        var site = world.getSpawnPos();
        baseX = site.x + SITE_OFFSET;
        baseZ = site.z;
        loadSiteNeighborhoods(world);
        biomes = BIOMESContentChecks.resolvedBiomes(world);
        List<String> failures = BIOMESContentChecks.failures();
        failures.addAll(BIOMESContentChecks.biomeFailures(world));
        if (!failures.isEmpty()) {
            fail(failures.toString());
            return;
        }
        List<String> blocks = BiomeSiteChecks.failures(world);
        if (!blocks.isEmpty()) {
            fail("recorded blocks differ: " + blocks);
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = FIXTURE_Y; y <= FIXTURE_Y + 5; y++) world.setBlock(baseX + dx, y, baseZ + dz, 0, 0);
                world.setBlock(baseX + dx, FIXTURE_Y, baseZ + dz, Block.DIRT.id, 0);
            }
        }
        world.setBlock(baseX, FIXTURE_Y, baseZ, BiomesFeature.mycelium.id, 0);
        world.setBlock(baseX, FIXTURE_Y + 1, baseZ, Block.TORCH.id, 0);
        refreshFixtureLight(world);
        int light = world.getLightLevel(baseX, FIXTURE_Y + 1, baseZ);
        if (light < 9) {
            fail("the lit fixture at " + coords() + " has light " + light + " after the explicit block-light pass");
            return;
        }
        next(Phase.SPREAD);
    }

    /**
     * ServerWorld#getBlockId returns air for unloaded chunks while chunk events are not being processed.
     * Load each recorded site and its 8 neighbours explicitly, so those reads observe generated terrain.
     */
    private static void loadSiteNeighborhoods(ServerWorld world) {
        for (BiomeFixture.Site site : BiomeFixture.SITES) {
            loadNeighborhood(world, site.chunkX(), site.chunkZ());
        }
        loadNeighborhood(world, BiomeFixture.RAVINE_X >> 4, BiomeFixture.RAVINE_Z >> 4);
    }

    private static void loadNeighborhood(ServerWorld world, int chunkX, int chunkZ) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.chunkCache.loadChunk(chunkX + dx, chunkZ + dz);
            }
        }
    }

    private static boolean spread(World world) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && world.getBlockId(baseX + dx, FIXTURE_Y, baseZ + dz) == BiomesFeature.mycelium.id) {
                    spreadTicks = phaseTicks;
                    return true;
                }
            }
        }
        return false;
    }

    private static void cover(ServerWorld world) {
        world.setBlock(baseX, FIXTURE_Y + 1, baseZ, Block.STONE.id, 0);
        refreshFixtureLight(world);
    }

    private static void refreshFixtureLight(ServerWorld world) {
        world.queueLightUpdate(LightType.BLOCK, baseX - 1, FIXTURE_Y, baseZ - 1,
            baseX + 1, FIXTURE_Y + 2, baseZ + 1);
        while (world.doLightingUpdates()) {
            // LightUpdate processes at most 500 entries per pass, as in the server's spawn-region loader.
        }
    }

    private static boolean dropsDirt() {
        return BiomesFeature.mycelium.getDroppedItemId(0, new Random(7L)) == Block.DIRT.id;
    }

    private static String coords() {
        return baseX + "," + FIXTURE_Y + "," + baseZ;
    }

    private static void next(Phase value) {
        phase = value;
        phaseTicks = 0;
    }

    private static void fail(String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-BIOMES-MULTIPLAYER: SERVER FAIL {reason={},biomes={},fixture={}}", reason, biomes, coords());
        Runtime.getRuntime().halt(1);
    }
}
