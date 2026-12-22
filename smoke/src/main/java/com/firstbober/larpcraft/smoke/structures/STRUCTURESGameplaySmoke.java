package com.firstbober.larpcraft.smoke.structures;

import com.firstbober.larpcraft.structures.StructureFixture;
import com.firstbober.larpcraft.structures.Structures;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.SmokeWorld;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ingame.DoubleChestScreen;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.LegacyChunkCache;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Environment(EnvType.CLIENT)
public final class STRUCTURESGameplaySmoke {
    private static final long TIMEOUT_MS = 120_000L;
    private static final List<String> FAILURES = new ArrayList<>();
    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static long deadline;
    private static boolean active;
    private static boolean priorScenarioFailed;

    private STRUCTURESGameplaySmoke() { }

    public static boolean started() { return active; }

    public static void start(Minecraft client) { start(client, false); }

    public static void start(Minecraft client, boolean precedingScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        active = true;
        priorScenarioFailed = precedingScenarioFailed;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        SmokeWorld.startSingleplayer(client, "larpcraft-structures-smoke", "Larpcraft Structures Smoke", StructureFixture.SEED);
    }

    public static void tick(Minecraft client) {
        try {
            tickChecked(client);
        } catch (Throwable error) {
            FAILURES.add("tick threw " + error);
            finish();
        }
    }

    private static void tickChecked(Minecraft client) {
        if (!active) return;
        if (System.currentTimeMillis() > deadline) {
            FAILURES.add("timeout loading mine " + StructureSmoke.MINE + " and village candidate " + StructureSmoke.VILLAGE);
            finish();
            return;
        }
        World world = client.world;
        ClientPlayerEntity player = client.player;
        if (world == null || player == null) return;
        if (!Structures.active()) {
            FAILURES.add("structures inactive at " + StructureSmoke.MINE + ": include blocks");
            finish();
            return;
        }
        METRICS.put("seed", world.getSeed());
        METRICS.put("mine", StructureSmoke.MINE);
        try {
            centerCache(world, StructureSmoke.MINE);
            var cart = StructureSmoke.checkMine(world, FAILURES, METRICS);
            METRICS.put("mineDigest", StructureSmoke.snapshot(world, StructureSmoke.MINE));
            if (cart != null) {
                SmokeWorld.placeAt(player, cart.x, cart.y + 1, cart.z);
                cart.interact(player);
                if (client.currentScreen instanceof DoubleChestScreen screen && screen.handler.slots.size() == 63
                    && screen.handler.getSlot(0).id == 0 && screen.handler.getSlot(26).id == 26) {
                    METRICS.put("cartGuiSlots", 27);
                } else FAILURES.add("chest cart did not open its 27 slots at " + cart.x + "," + cart.y + "," + cart.z);
                client.setScreen(null);
            }
            var village = StructureSmoke.findVillage(world);
            if (village == null) FAILURES.add("no village with a blacksmith near candidate " + StructureSmoke.VILLAGE);
            else {
                centerCache(world, new StructureSmoke.Site(village.startChunkX(), village.startChunkZ()));
                StructureSmoke.checkVillage(world, village, FAILURES, METRICS);
            }
        } catch (Throwable error) {
            FAILURES.add("tick check threw " + error + " while checking mine " + StructureSmoke.MINE
                + " and village candidate " + StructureSmoke.VILLAGE);
        }
        if (System.currentTimeMillis() > deadline) FAILURES.add("deadline expired checking " + StructureSmoke.MINE + " and " + StructureSmoke.VILLAGE);
        finish();
    }

    static void centerCache(World world, StructureSmoke.Site site) {
        if (world.getChunkSource() instanceof LegacyChunkCache cache) cache.setSpawnPoint(site.x(), site.z());
    }

    private static void finish() {
        if (!active) return;
        active = false;
        METRICS.put("priorScenarioFailed", priorScenarioFailed);
        boolean passed = FAILURES.isEmpty() && !priorScenarioFailed;
        if (passed) SmokeChecks.LOGGER.info("LARPCRAFT-STRUCTURES-SMOKE: PASS {}", METRICS);
        else SmokeChecks.LOGGER.error("LARPCRAFT-STRUCTURES-SMOKE: FAIL {{reason={},metrics={}}}", FAILURES, METRICS);
        System.exit(passed ? 0 : 1);
    }
}
