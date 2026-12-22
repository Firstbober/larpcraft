package com.firstbober.larpcraft.smoke.mobs;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.entity.CaveSpiderEntity;
import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import com.firstbober.larpcraft.mobs.entity.EndermanEntity;
import com.firstbober.larpcraft.mobs.entity.SilverfishEntity;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.client.registry.EntityHandlerRegistry;
import net.modificationstation.stationapi.api.client.registry.MobHandlerRegistry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Client half of mobs loopback: receives each registered mob and a pearl, then accepts the pearl teleport. */
@Environment(EnvType.CLIENT)
public final class MOBSMultiplayerClientSmoke {
    private static final long TIMEOUT_MS = 150_000L;
    private static final int TRACK_TIMEOUT_TICKS = 200;
    private static final double TRACK_RADIUS = 4.0;

    private enum Phase {IDLE, JOIN, TRACK, PEARL, DONE}

    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int baseX;
    private static int baseZ;
    private static int phaseTicks;
    private static boolean endermanTracked;
    private static boolean spiderTracked;
    private static boolean silverfishTracked;
    private static boolean pearlTracked;

    private MOBSMultiplayerClientSmoke() {
    }

    public static void start(Minecraft client, int port) {
        phase = Phase.JOIN;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phaseTicks = 0;
        endermanTracked = false;
        spiderTracked = false;
        silverfishTracked = false;
        pearlTracked = false;
        METRICS.clear();
        if (client.player == null || !client.player.world.isRemote) {
            client.setScreen(new ConnectScreen(client, "127.0.0.1", port));
        }
    }

    public static boolean started() {
        return phase != Phase.IDLE && phase != Phase.DONE;
    }

    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + phase + " after " + phaseTicks + " ticks");
            return;
        }
        ClientPlayerEntity player = client.player;
        World world = client.world;
        if (phase == Phase.JOIN) {
            if (player == null || world == null || !world.isRemote) return;
            player.releaseAllKeys();
            baseX = world.getSpawnPos().x + 32;
            baseZ = world.getSpawnPos().z;
            if (Math.abs(player.x - (baseX + 0.5)) >= 0.1 || Math.abs(player.z - (baseZ + 0.5)) >= 0.1) return;
            List<String> contentFailures = MOBSContentChecks.failures();
            if (!contentFailures.isEmpty()) {
                fail("client EntityRegistry is missing mobs content: " + contentFailures);
                return;
            }
            METRICS.put("clientEntityRegistry", "mobs+pearl=registered");
            boolean endermanHandler = MobHandlerRegistry.INSTANCE.get(MobsFeature.ENDERMAN) != null;
            boolean spiderHandler = MobHandlerRegistry.INSTANCE.get(MobsFeature.CAVE_SPIDER) != null;
            boolean silverfishHandler = MobHandlerRegistry.INSTANCE.get(MobsFeature.SILVERFISH) != null;
            boolean pearlHandler = EntityHandlerRegistry.INSTANCE.get(MobsFeature.ENDER_PEARL) != null;
            METRICS.put("clientEntityHandlers", "enderman=" + endermanHandler + ",caveSpider=" + spiderHandler
                + ",silverfish=" + silverfishHandler + ",pearl=" + pearlHandler);
            if (!endermanHandler || !spiderHandler || !silverfishHandler || !pearlHandler) {
                fail("client StationAPI entity handlers are missing");
                return;
            }
            phase = Phase.TRACK;
            phaseTicks = 0;
            METRICS.put("site", baseX + ",100," + baseZ);
            return;
        }
        if (player == null || world == null || !world.isRemote) return;
        phaseTicks++;
        if (phase == Phase.TRACK) {
            trackMobs(world);
            if (endermanTracked && spiderTracked && silverfishTracked) {
                phase = Phase.PEARL;
                phaseTicks = 0;
            } else if (phaseTicks > TRACK_TIMEOUT_TICKS) {
                fail("missing tracked mobs after " + TRACK_TIMEOUT_TICKS + " ticks: enderman=" + endermanTracked
                    + ", caveSpider=" + spiderTracked + ", silverfish=" + silverfishTracked + ", player=" + position(player));
            }
            return;
        }
        if (phase == Phase.PEARL) {
            if (!pearlTracked) trackPearl(world, player);
            if (player.z > baseZ + 10.0 && pearlTracked) {
                METRICS.put("teleportAcceptedAt", player.x + "," + player.y + "," + player.z);
                pass();
            } else if (phaseTicks > 150) {
                fail("server did not accept the pearl teleport; player z=" + player.z + ", pearlTracked=" + pearlTracked);
            }
        }
    }

    private static void trackMobs(World world) {
        if (!endermanTracked) {
            EndermanEntity enderman = findAt(world, EndermanEntity.class, baseX + 5.5, 100.0, baseZ + 20.5);
            if (enderman != null) {
                endermanTracked = true;
                checkId("enderman", enderman, "enderman");
                check("enderman spawn state missing: creepy=" + enderman.isCreepy() + ", carried=" + enderman.getCarriedBlock(),
                    enderman.isCreepy() && enderman.getCarriedBlock() == net.minecraft.block.Block.DIRT.id);
                METRICS.put("endermanPosition", position(enderman));
                METRICS.put("endermanCreepyAtSpawn", enderman.isCreepy());
                METRICS.put("endermanCarriedAtSpawn", enderman.getCarriedBlock());
            }
        }
        if (!spiderTracked) {
            CaveSpiderEntity spider = findAt(world, CaveSpiderEntity.class, baseX + 15.5, 100.0, baseZ + 20.5);
            if (spider != null) {
                spiderTracked = true;
                checkId("cave_spider", spider, "cave_spider");
                METRICS.put("caveSpiderPosition", position(spider));
            }
        }
        if (!silverfishTracked) {
            SilverfishEntity silverfish = findAt(world, SilverfishEntity.class, baseX + 25.5, 100.0, baseZ + 20.5);
            if (silverfish != null) {
                silverfishTracked = true;
                checkId("silverfish", silverfish, "silverfish");
                METRICS.put("silverfishPosition", position(silverfish));
            }
        }
        METRICS.put("trackedMobCount", (endermanTracked ? 1 : 0) + (spiderTracked ? 1 : 0) + (silverfishTracked ? 1 : 0));
    }

    private static void trackPearl(World world, ClientPlayerEntity player) {
        for (Object value : world.entities) {
            if (!(value instanceof EnderPearlEntity pearl) || pearl.dead) continue;
            pearlTracked = true;
            checkId("ender_pearl", pearl, "ender_pearl");
            METRICS.put("pearlPosition", position(pearl));
            METRICS.put("pearlOwnerTracked", pearl.getOwner() == player);
            return;
        }
    }

    private static <T extends Entity> T findAt(World world, Class<T> type, double x, double y, double z) {
        T nearest = null;
        double nearestDistance = TRACK_RADIUS * TRACK_RADIUS;
        for (Object value : world.entities) {
            if (!type.isInstance(value)) continue;
            Entity entity = (Entity) value;
            if (entity.dead) continue;
            double dx = entity.x - x;
            double dy = entity.y - y;
            double dz = entity.z - z;
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance <= nearestDistance) {
                nearest = type.cast(entity);
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private static void checkId(String path, Entity entity, String expected) {
        String identifier = EntityRegistry.getId(entity);
        check("entity type was " + identifier + " instead of " + expected, (MobsFeature.MOD_ID + ":" + expected).equals(identifier));
        METRICS.put(path + "RegistryId", identifier);
    }

    private static String position(Entity entity) {
        return entity.x + "," + entity.y + "," + entity.z;
    }

    private static void check(String reason, boolean passed) {
        if (!passed) fail(reason);
    }

    private static void pass() {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.info("LARPCRAFT-MOBS-MULTIPLAYER: CLIENT OK {}", METRICS);
        System.exit(0);
    }

    private static void fail(String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-MOBS-MULTIPLAYER: CLIENT FAIL {reason={},metrics={}}", reason, METRICS);
        System.exit(1);
    }
}
