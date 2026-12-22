package com.firstbober.larpcraft.smoke.biomes;

import com.firstbober.larpcraft.biomes.BiomesFeature;
import com.firstbober.larpcraft.biomes.BiomeFixture;
import com.firstbober.larpcraft.biomes.BiomeKind;
import com.firstbober.larpcraft.biomes.BiomeOverlay;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.SmokeWorld;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.modificationstation.stationapi.api.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.client.StationRenderAPI;
import net.modificationstation.stationapi.api.client.render.model.BakedModel;
import net.modificationstation.stationapi.api.client.render.model.BakedModelManager;
import net.modificationstation.stationapi.api.client.render.model.BakedQuad;
import net.modificationstation.stationapi.api.client.texture.MissingSprite;
import net.modificationstation.stationapi.api.client.texture.Sprite;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Singleplayer scenario on the fixture seed: every recorded column resolves to its recorded biome, the ones
 * the player can reach in the time show their blocks, the baked mycelium model resolves, and a region the
 * server has dropped is reloaded unchanged. The player travels in hops the server accepts (under ten blocks
 * a tick, always descending a little), because Beta 1.7.3 disconnects anyone who moves further per packet.
 */
@Environment(EnvType.CLIENT)
public final class BIOMESGameplaySmoke {
    private static final String MOD_ID = "larpcraft-biomes";
    private static final String WORLD_DIR = "larpcraft-biomes-smoke";
    private static final String WORLD_NAME = "Larpcraft Biomes Smoke";
    private static final long TIMEOUT_MS = 120_000L;
    /** Just under the server's "moved too quickly" limit of ten blocks. */
    private static final double SPEED = 9.9;
    private static final double RISE = 9.5;
    private static final double CRUISE_Y = 126.0;
    /** More than the 0.03125 a packet must descend to count as falling rather than floating. */
    private static final double SINK = 0.05;
    /** The tour: the origin's sites, then the dome; the cold coast is left to the loopback server. */
    private static final List<BiomeFixture.Site> TOUR = List.of(BiomeFixture.OCEAN, BiomeFixture.VANILLA,
        BiomeFixture.RIVER, BiomeFixture.MUSHROOM_FIELDS);
    private static final int DETOUR = 320;
    private static final int DETOUR_TICKS = 60;
    private static final long ARRIVAL_TIMEOUT_MS = 15_000L;

    private enum Phase { WAIT_WORLD, LABELS, TOUR, DETOUR, RETURN, DONE }

    private static final List<String> FAILURES = new ArrayList<>();
    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static Phase phase = Phase.DONE;
    private static long deadline;
    private static long arrivalDeadline;
    private static int tourIndex;
    private static int detourTicks;
    private static long firstSample;
    private static boolean finished;
    private static boolean priorScenarioFailed;
    private static boolean sitesPassed;
    private static double tourX;
    private static double tourZ;

    private BIOMESGameplaySmoke() {
    }

    public static boolean started() {
        return phase != Phase.DONE && !finished;
    }

    public static void start(Minecraft client) {
        start(client, false);
    }

    /** Opens a fresh world of the fixture seed; {@code priorScenarioFailed} makes the exit status carry an earlier failure. */
    public static void start(Minecraft client, boolean precedingScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        METRICS.put("priorScenarioFailed", precedingScenarioFailed);
        METRICS.put("seed", BiomeFixture.SEED);
        METRICS.put("labels", false);
        METRICS.put("precipitation", false);
        METRICS.put("model", false);
        METRICS.put("sites", false);
        METRICS.put("ravine", false);
        METRICS.put("reloadedRegionIdentical", false);
        priorScenarioFailed = precedingScenarioFailed;
        finished = false;
        tourIndex = 0;
        detourTicks = 0;
        firstSample = 0;
        sitesPassed = true;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phase = Phase.WAIT_WORLD;
        SmokeWorld.startSingleplayer(client, WORLD_DIR, WORLD_NAME, BiomeFixture.SEED);
    }

    public static void tick(Minecraft client) {
        if (finished || phase == Phase.DONE) return;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + phase + " at " + position(client) + " tour=" + tourIndex);
            finish(client);
            return;
        }
        ClientPlayerEntity player = client.player;
        World world = client.world;
        if (player == null || world == null) return;
        if (!Features.isInitialized(MOD_ID)) return;
        switch (phase) {
            case WAIT_WORLD -> {
                if (world.getChunkFromPos((int) Math.floor(player.x), (int) Math.floor(player.z)).isEmpty()) return;
                phase = Phase.LABELS;
            }
            case LABELS -> {
                checkLabels(world);
                checkModel(world, player);
                nextSite();
            }
            case TOUR -> {
                if (!fly(player, tourX, tourZ)) return;
                if (!atSite(world)) {
                    if (System.currentTimeMillis() > arrivalDeadline) {
                        BiomeFixture.Site site = TOUR.get(tourIndex);
                        fail("the chunk at " + tourX + "," + tourZ + " did not arrive; player at " + position(client));
                        sitesPassed = false;
                        METRICS.put("visited" + site.name(), false);
                        METRICS.put(site.name() + "Passed", false);
                        tourIndex++;
                        nextSite();
                    }
                    return;
                }
                checkSite(world);
            }
            case DETOUR -> {
                if (fly(player, tourX, tourZ)) {
                    if (++detourTicks >= DETOUR_TICKS) {
                        tourX = BiomeFixture.MUSHROOM_FIELDS.x() + 0.5;
                        tourZ = BiomeFixture.MUSHROOM_FIELDS.z() + 0.5;
                        phase = Phase.RETURN;
                    }
                }
            }
            case RETURN -> {
                if (!fly(player, tourX, tourZ) || !atSite(world)) return;
                long again = sample(world, BiomeFixture.MUSHROOM_FIELDS.x(), BiomeFixture.MUSHROOM_FIELDS.z());
                boolean identical = again == firstSample;
                METRICS.put("reloadedRegionIdentical", identical);
                if (!identical) fail("the dome region changed after it was dropped and reloaded: " + firstSample + " -> " + again);
                METRICS.put("sites", sitesPassed);
                METRICS.put("blocksScreenshot", SmokeWorld.screenshot(client));
                finish(client);
            }
            default -> {
            }
        }
    }

    /** The biome, its flags and its 1x1 and 16x16 lookups agree for every recorded column. */
    private static void checkLabels(World world) {
        BiomeSource source = world.method_1781();
        List<String> wrong = new ArrayList<>();
        Map<String, String> labels = new LinkedHashMap<>();
        for (BiomeFixture.Site site : BiomeFixture.SITES) {
            Biome biome = source.getBiome(site.x(), site.z());
            BiomeKind expected = site.kind();
            if (expected != null && biome != BiomeOverlay.resolve(expected)) wrong.add(site.name() + " -> " + biome.name);
            Biome[] area = source.getBiomesInArea(site.chunkX() * 16, site.chunkZ() * 16, 16, 16);
            if (area[(site.x() & 15) * 16 + (site.z() & 15)] != biome) wrong.add(site.name() + " differs in the 16x16 lookup");
            labels.put(site.name(), biome.name);
            boolean frozen = expected == BiomeKind.FROZEN_OCEAN || expected == BiomeKind.FROZEN_RIVER;
            if (expected != null && (biome.canSnow() != frozen || biome.canRain() == frozen)) wrong.add(site.name() + " rains=" + biome.canRain() + " snows=" + biome.canSnow());
        }
        if (!Biome.TUNDRA.canSnow()) wrong.add("tundra no longer snows");
        METRICS.put("biomes", labels);
        METRICS.put("labels", wrong.isEmpty());
        METRICS.put("precipitation", wrong.isEmpty());
        if (!wrong.isEmpty()) fail("biome resolution or precipitation differed: " + wrong);
    }

    /** Mycelium's baked model has real quads with stitched sprites and no tint; its name translates. */
    private static void checkModel(World world, ClientPlayerEntity player) {
        int x = (int) Math.floor(player.x);
        int y = (int) Math.floor(player.y) - 1;
        int z = (int) Math.floor(player.z);
        world.setBlock(x, y, z, BiomesFeature.mycelium.id, 0);
        BlockState state = world.getBlockState(x, y, z);
        BakedModelManager manager = StationRenderAPI.getBakedModelManager();
        BakedModel model = manager.getBlockModels().getModel(state);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, new Random(1L)));
        for (Direction face : Direction.values()) quads.addAll(model.getQuads(state, face, new Random(1L)));
        boolean stitched = !quads.isEmpty();
        for (BakedQuad quad : quads) {
            Sprite sprite = quad.getSprite();
            stitched &= sprite != null && !MissingSprite.getMissingSpriteId().equals(sprite.getContents().getId());
        }
        world.setBlock(x, y, z, 0, 0);
        String translation = I18n.getTranslation("tile." + MOD_ID + "." + BiomesFeature.MYCELIUM_PATH);
        boolean untinted = BiomesFeature.mycelium.getColorMultiplier(world, x, y, z) == 0xffffff;
        boolean passed = model != manager.getMissingModel() && stitched && untinted && "Mycelium".equals(translation);
        METRICS.put("myceliumQuads", quads.size());
        METRICS.put("model", passed);
        if (!passed) fail("mycelium's model, tint or name was wrong: quads=" + quads.size() + " stitched=" + stitched
            + " translation=" + translation);
    }

    private static void nextSite() {
        if (tourIndex >= TOUR.size()) {
            tourX = BiomeFixture.MUSHROOM_FIELDS.x() + DETOUR + 0.5;
            tourZ = BiomeFixture.MUSHROOM_FIELDS.z() + 0.5;
            detourTicks = 0;
            phase = Phase.DETOUR;
            return;
        }
        BiomeFixture.Site site = TOUR.get(tourIndex);
        tourX = site.x() + 0.5;
        tourZ = site.z() + 0.5;
        arrivalDeadline = System.currentTimeMillis() + ARRIVAL_TIMEOUT_MS;
        phase = Phase.TOUR;
    }

    private static boolean atSite(World world) {
        return world.getChunkFromPos((int) tourX, (int) tourZ).isEmpty() == false;
    }

    private static void checkSite(World world) {
        BiomeFixture.Site site = TOUR.get(tourIndex);
        List<String> wrong = BiomeSiteChecks.siteFailures(world, site);
        boolean sitePassed = wrong.isEmpty();
        if (!sitePassed) {
            fail(site.name() + ": " + wrong);
            sitesPassed = false;
        }
        if (site == BiomeFixture.RIVER) {
            List<String> ravineWrong = BiomeSiteChecks.ravineFailures(world);
            boolean ravinePassed = ravineWrong.isEmpty();
            METRICS.put("ravine", ravinePassed);
            if (!ravinePassed) fail("ravine: " + ravineWrong);
        }
        if (site == BiomeFixture.MUSHROOM_FIELDS) {
            firstSample = sample(world, site.x(), site.z());
        }
        METRICS.put("visited" + site.name(), true);
        METRICS.put(site.name() + "Passed", sitePassed);
        tourIndex++;
        nextSite();
    }

    /**
     * Moves the player one hop towards the column: under ten blocks sideways, rising to the cruise height or
     * sinking a little, so the server sees neither a jump, a float nor a wrong move.
     */
    private static boolean fly(ClientPlayerEntity player, double targetX, double targetZ) {
        double dx = targetX - player.x;
        double dz = targetZ - player.z;
        double distance = Math.hypot(dx, dz);
        double x = player.x;
        double z = player.z;
        double y = player.y;
        if (distance > SPEED) {
            x += dx / distance * SPEED;
            z += dz / distance * SPEED;
            y = y < CRUISE_Y ? Math.min(CRUISE_Y, y + RISE) : y - SINK;
        } else {
            x = targetX;
            z = targetZ;
            y = Math.min(CRUISE_Y, y + RISE);
        }
        player.velocityX = 0.0;
        player.velocityY = 0.0;
        player.velocityZ = 0.0;
        player.setPositionAndAngles(x, y, z, 0.0F, 0.0F);
        return distance <= SPEED;
    }

    /** A digest of every sixteenth column of a chunk from bedrock to y = 100. */
    private static long sample(World world, int x, int z) {
        long digest = 1125899906842597L;
        int baseX = x & ~15;
        int baseZ = z & ~15;
        for (int localX = 0; localX < 16; localX += 2) {
            for (int localZ = 0; localZ < 16; localZ += 2) {
                for (int y = 1; y <= 100; y++) {
                    digest = 31L * digest + world.getBlockId(baseX + localX, y, baseZ + localZ);
                }
            }
        }
        return digest;
    }

    private static String position(Minecraft client) {
        ClientPlayerEntity player = client.player;
        return player == null ? "no player" : player.x + "," + player.y + "," + player.z;
    }

    private static void fail(String reason) {
        FAILURES.add(reason);
    }

    private static void finish(Minecraft client) {
        if (finished) return;
        finished = true;
        phase = Phase.DONE;
        boolean passed = FAILURES.isEmpty() && !priorScenarioFailed;
        if (passed) {
            SmokeChecks.LOGGER.info("LARPCRAFT-BIOMES-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-BIOMES-SMOKE: FAIL {} metrics={}", FAILURES, METRICS);
        }
        com.firstbober.larpcraft.smoke.client.ScenarioChain.next(client, "larpcraft-biomes", !passed);
    }
}
