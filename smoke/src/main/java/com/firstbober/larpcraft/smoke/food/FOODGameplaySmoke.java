package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.food.FoodFeature;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.SmokeWorld;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleplayer checks for the Beta 1.8 food jar: seeds, the stem's growth, fruiting and drops, the furnace,
 * the melon link, crafting, mob drops, food use with and without {@code larpcraft-hunger}, and the creative
 * catalog and pick block when that jar is present. Each check runs in its own frame; the eating checks span
 * the use timer.
 */
@Environment(EnvType.CLIENT)
public final class FOODGameplaySmoke {
    private static final String MOD_ID = "larpcraft-food";
    private static final String WORLD_DIR = "larpcraft-food-smoke";
    private static final long SEED = 20261221L;
    private static final long TIMEOUT_MS = 120_000L;
    private static final int RUNWAY_LENGTH = 16;
    private static final int HALF_WIDTH = 12;

    private static final List<String> FAILURES = new ArrayList<>();
    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static boolean active;
    private static boolean finished;
    private static boolean prepared;
    private static boolean priorScenarioFailed;
    private static long deadline;
    private static int baseX;
    private static int baseZ;
    private static int floorY;
    private static Block melon;
    private static List<Check> checks = List.of();
    private static int checkIndex;
    private static int checkTick;
    private static final Setup NO_SETUP = (client, player) -> { };

    private FOODGameplaySmoke() {
    }

    public static boolean started() {
        return active && !finished;
    }

    public static void started(boolean value) {
        active = value;
    }

    public static void start(Minecraft client) {
        start(client, false);
    }

    /** {@code precedingScenarioFailed} makes this scenario's exit status carry an earlier failure. */
    public static void start(Minecraft client, boolean precedingScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        priorScenarioFailed = precedingScenarioFailed;
        prepared = false;
        finished = false;
        checkIndex = 0;
        checkTick = 0;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        METRICS.put("priorScenarioFailed", precedingScenarioFailed);
        METRICS.put("hungerLoaded", Features.isEnabled("larpcraft-hunger"));
        METRICS.put("blocksLoaded", Features.isEnabled("larpcraft-blocks"));
        started(true);
        // Alone, this scenario opens its own world; after another gameplay scenario it reuses the open one.
        if (client.world == null) SmokeWorld.startSingleplayer(client, WORLD_DIR, "Larpcraft Food Smoke", SEED);
    }

    public static void tick(Minecraft client) {
        if (!started()) return;
        String current = checkIndex < checks.size() ? checks.get(checkIndex).name() : "preparing";
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + current + " at site x=" + baseX + " y=" + floorY + " z=" + baseZ);
            finish(client);
            return;
        }
        if (!Features.isInitialized(MOD_ID)) return;
        ClientPlayerEntity player = client.player;
        World world = client.world;
        if (player == null || world == null) return;
        if (!prepared) {
            prepare(world, player);
            return;
        }
        Check check = checks.get(checkIndex);
        int tick = ++checkTick;
        try {
            if (tick == 1) check.setup().run(client, player);
            if (!check.verify().run(client, player, tick)) return;
        } catch (RuntimeException exception) {
            fail(check.name() + ": " + exception);
        }
        checkIndex++;
        checkTick = 0;
        if (checkIndex == checks.size()) finish(client);
    }

    // --- site and check list ------------------------------------------------------------------------------

    private static void prepare(World world, ClientPlayerEntity player) {
        prepared = true;
        baseX = world.getSpawnPos().x;
        baseZ = world.getSpawnPos().z;
        floorY = Math.max(SmokeWorld.spawnTopY(world, baseX, baseZ) + 3, 100);
        SmokeWorld.buildRunway(world, baseX, baseZ, floorY, RUNWAY_LENGTH, HALF_WIDTH);
        SmokeWorld.placeAt(player, baseX + 0.5, floorY + 1 + player.standingEyeHeight + 0.1, baseZ + 0.5);
        player.setPositionAndAngles(player.x, player.y, player.z, 0.0F, 5.0F);
        player.releaseAllKeys();
        // Full daylight: a stem grows only under raw light 9 at the block above it.
        world.setTime(6000L);
        for (int i = 0; i < player.inventory.main.length; i++) player.inventory.main[i] = null;
        melon = Features.isEnabled("larpcraft-blocks")
            ? BlockRegistry.INSTANCE.get(Identifier.of("larpcraft-blocks:melon")) : null;
        FoodStemChecks.buildSite(world, baseX, baseZ, floorY);
        List<Check> list = new ArrayList<>();
        list.add(new Check("names", NO_SETUP, (client, player2, tick) -> checkNames()));
        list.add(new Check("seeds", NO_SETUP, (client, player2, tick) -> FoodStemChecks.seeds(player2, world, baseX, baseZ, floorY)));
        list.add(new Check("stemGrowth", NO_SETUP, (client, player2, tick) -> FoodStemChecks.grow(world, baseX, baseZ, floorY)));
        list.add(new Check("stemFruit", NO_SETUP, (client, player2, tick) -> FoodStemChecks.fruit(world, baseX, baseZ, floorY, melon)));
        list.add(new Check("screenshot", NO_SETUP, (client, player2, tick) -> {
            METRICS.put("foodScreenshot", SmokeWorld.screenshot(client));
            return true;
        }));
        list.add(new Check("stemDrops", NO_SETUP, (client, player2, tick) -> FoodStemChecks.drops(world, baseX, baseZ, floorY)));
        list.add(new Check("stemBreaks", (client, player2) -> FoodStemChecks.breakStems(world, baseX, baseZ, floorY),
            (client, player2, tick) -> FoodStemChecks.breaks(world, baseX, baseZ, floorY, tick)));
        list.add(new Check("furnace", (client, player2) -> FoodCookingChecks.smelt(world, baseX, baseZ, floorY),
            (client, player2, tick) -> FoodCookingChecks.verifySmelting()));
        list.add(new Check("melonDrop", (client, player2) -> FoodCookingChecks.breakMelon(world, player2, baseX, baseZ, floorY, melon),
            (client, player2, tick) -> FoodCookingChecks.verifyMelonDrop(melon)));
        list.add(new Check("recipes", NO_SETUP, (client, player2, tick) -> FoodCookingChecks.checkRecipes(melon)));
        list.add(new Check("mobDrops", NO_SETUP, (client, player2, tick) -> checkMobDrops(world, baseX, baseZ, floorY)));
        if (Features.isEnabled("larpcraft-hunger")) {
            for (Item food : FoodFeature.FOODS) list.add(FoodEatingChecks.eat(food));
        } else {
            list.add(new Check("inertFoods", NO_SETUP, (client, player2, tick) -> checkInertFoods(player2)));
        }
        list.add(new Check("creative", (client, player2) -> FoodStemChecks.placePickBlockStem(world, baseX, baseZ, floorY),
            (client, player2, tick) -> checkCreative(player2, world, baseX, baseZ, floorY)));
        checks = list;
    }

    // --- names, mobs, inert foods, creative ----------------------------------------------------------------

    private static boolean checkNames() {
        boolean passed = "Steak".equals(I18n.getTranslation("item." + MOD_ID + ".cooked_beef"))
            && "Melon Seeds".equals(I18n.getTranslation("item." + MOD_ID + ".melon_seeds"))
            && "Rotten Flesh".equals(I18n.getTranslation("item." + MOD_ID + ".rotten_flesh"))
            && "Melon Stem".equals(I18n.getTranslation("tile." + MOD_ID + ".melon_stem"));
        METRICS.put("names", passed);
        if (!passed) fail("the item or stem names did not translate from this jar's language file: steak="
            + I18n.getTranslation("item." + MOD_ID + ".cooked_beef") + " stem=" + I18n.getTranslation("tile." + MOD_ID + ".melon_stem"));
        return true;
    }

    /** Twelve zombies and twelve chickens die by damage; every drop is counted by item. */
    private static boolean checkMobDrops(World world, int baseX, int baseZ, int floorY) {
        int flesh = 0;
        int feathersFromZombies = 0;
        int feathers = 0;
        int fleshFromChickens = 0;
        for (int i = 0; i < 12; i++) {
            int zombieDrops = kill(world, new ZombieEntity(world), baseX + 4, floorY + 1, baseZ + 6, FoodFeature.rottenFlesh.id, Item.FEATHER.id);
            flesh += zombieDrops & 0xFFFF;
            feathersFromZombies += zombieDrops >>> 16;
            int chickenDrops = kill(world, new ChickenEntity(world), baseX + 6, floorY + 1, baseZ + 6, FoodFeature.rottenFlesh.id, Item.FEATHER.id);
            fleshFromChickens += chickenDrops & 0xFFFF;
            feathers += chickenDrops >>> 16;
        }
        boolean passed = feathersFromZombies == 0 && fleshFromChickens == 0 && flesh > 0 && feathers > 0;
        METRICS.put("zombieFlesh", flesh);
        METRICS.put("zombieFeathers", feathersFromZombies);
        METRICS.put("chickenFeathers", feathers);
        METRICS.put("chickenFlesh", fleshFromChickens);
        METRICS.put("mobDrops", passed);
        if (!passed) fail("zombies dropped " + flesh + " flesh and " + feathersFromZombies + " feathers; chickens "
            + feathers + " feathers and " + fleshFromChickens + " flesh at x=" + (baseX + 4) + " y=" + (floorY + 1) + " z=" + (baseZ + 6));
        return true;
    }

    /**
     * Kills the entity where it stands and returns how many of the two items it dropped, packed as
     * {@code first | second << 16}; the dropped entities are removed again.
     */
    private static int kill(World world, LivingEntity mob, int x, int y, int z, int first, int second) {
        mob.setPosition(x + 0.5, y, z + 0.5);
        world.spawnEntity(mob);
        mob.damage(null, 1000);
        int firstCount = 0;
        int secondCount = 0;
        for (Object entity : world.entities) {
            if (!(entity instanceof ItemEntity item) || item.dead || item.stack == null) continue;
            if (Math.abs(item.x - x) > 1.5 || Math.abs(item.z - z) > 1.5) continue;
            if (item.stack.itemId == first) firstCount++;
            if (item.stack.itemId == second) secondCount++;
            item.dead = true;
        }
        mob.dead = true;
        return firstCount | secondCount << 16;
    }

    /** Without {@code larpcraft-hunger} every right-click on a food changes nothing. */
    private static boolean checkInertFoods(ClientPlayerEntity player) {
        boolean passed = true;
        for (Item food : FoodFeature.FOODS) {
            ItemStack stack = new ItemStack(food, 3);
            player.inventory.main[player.inventory.selectedSlot] = stack;
            player.health = 10;
            ItemStack result = stack.use(player.world, player);
            boolean inert = result == stack && stack.count == 3 && player.health == 10
                && player.inventory.main[player.inventory.selectedSlot] == stack;
            METRICS.put("inert." + food.getTranslationKey(), inert);
            passed &= inert;
        }
        player.inventory.main[player.inventory.selectedSlot] = null;
        if (!passed) fail("without larpcraft-hunger a food changed its stack, the health or the inventory on use");
        return true;
    }

    /** With {@code larpcraft-creative} the catalog lists all seven items and pick block on a stem yields seeds. */
    private static boolean checkCreative(ClientPlayerEntity player, World world, int baseX, int baseZ, int floorY) {
        int[] stem = FoodStemChecks.pickBlockStem(baseX, baseZ, floorY);
        boolean loaded = Features.isEnabled("larpcraft-creative");
        METRICS.put("creativeChecked", loaded);
        if (!loaded) {
            FoodStemChecks.clearStem(world, stem);
            return true;
        }
        boolean catalog = true;
        for (Item item : FoodFeature.ITEMS) catalog &= catalogContains(item.id);
        boolean picked = false;
        try {
            Class<?> pickBlock = Class.forName("com.firstbober.larpcraft.creative.PickBlock");
            Method target = pickBlock.getMethod("targetItem", net.minecraft.entity.player.PlayerEntity.class, World.class, int.class, int.class, int.class);
            Method pick = pickBlock.getMethod("pick", net.minecraft.entity.player.PlayerEntity.class, int.class, int.class);
            int itemId = (Integer) target.invoke(null, player, world, stem[0], stem[1], stem[2]);
            // The creative scenario leaves the player in survival, where pick block selects a stack already held.
            player.inventory.main[0] = new net.minecraft.item.ItemStack(FoodFeature.melonSeeds.id, 1, 0);
            picked = itemId == FoodFeature.melonSeeds.id && (Boolean) pick.invoke(null, player, itemId, 0)
                && player.inventory.selectedSlot == 0
                && player.inventory.main[0] != null && player.inventory.main[0].itemId == itemId;
        } catch (ReflectiveOperationException exception) {
            fail("could not drive the optional creative pick block: " + exception);
        }
        FoodStemChecks.clearStem(world, stem);
        player.inventory.main[player.inventory.selectedSlot] = null;
        METRICS.put("creativeCatalog", catalog);
        METRICS.put("pickBlockSeeds", picked);
        if (!catalog) fail("the creative catalog did not contain every food item and the seeds");
        if (!picked) fail("creative pick block did not yield melon seeds for a stem at x=" + stem[0] + " y=" + stem[1] + " z=" + stem[2]);
        return true;
    }

    private static boolean catalogContains(int itemId) {
        try {
            Class<?> catalog = Class.forName("com.firstbober.larpcraft.creative.client.CreativeCatalog");
            Object result = catalog.getMethod("all").invoke(null);
            for (Object entry : (Iterable<?>) result) {
                if (entry instanceof ItemStack stack && stack.itemId == itemId) return true;
            }
        } catch (ReflectiveOperationException exception) {
            fail("could not read the optional creative catalog: " + exception);
        }
        return false;
    }

    // --- verdict ------------------------------------------------------------------------------------------

    static void fail(String reason) {
        FAILURES.add(reason);
    }

    static void metric(String key, Object value) {
        METRICS.put(key, value);
    }

    /** Every item entity of one item within a block and a half of a position, ignoring dead ones. */
    static int countDrops(World world, int itemId, int x, int y, int z) {
        int count = 0;
        for (Object entity : world.entities) {
            if (entity instanceof ItemEntity item && !item.dead && item.stack != null && item.stack.itemId == itemId
                && Math.abs(item.x - x) <= 1.5 && Math.abs(item.z - z) <= 1.5) count++;
        }
        return count;
    }

    static void clearDrops(World world, int x, int y, int z) {
        for (Object entity : world.entities) {
            if (entity instanceof ItemEntity item && Math.abs(item.x - x) <= 2.0 && Math.abs(item.z - z) <= 2.0) item.dead = true;
        }
    }

    private static void finish(Minecraft client) {
        if (finished) return;
        finished = true;
        started(false);
        boolean passed = FAILURES.isEmpty() && !priorScenarioFailed;
        if (passed) {
            SmokeChecks.LOGGER.info("LARPCRAFT-FOOD-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-FOOD-SMOKE: FAIL {} metrics={}", FAILURES, METRICS);
        }
        // The next loaded content scenario runs next (biomes opens a world of its own); the last verdict carries
        // this run's exit status.
        com.firstbober.larpcraft.smoke.client.ScenarioChain.next(client, "larpcraft-food", !passed);
    }

    interface Setup {
        void run(Minecraft client, ClientPlayerEntity player);
    }

    interface Verify {
        /** Returns true once the check is over; it is called once per client tick after the setup. */
        boolean run(Minecraft client, ClientPlayerEntity player, int tick);
    }

    record Check(String name, Setup setup, Verify verify) {
    }
}
