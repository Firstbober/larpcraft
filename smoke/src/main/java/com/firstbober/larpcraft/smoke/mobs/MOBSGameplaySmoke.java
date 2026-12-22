package com.firstbober.larpcraft.smoke.mobs;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.EndermanRules;
import com.firstbober.larpcraft.mobs.block.InfestedBlock;
import com.firstbober.larpcraft.mobs.entity.CaveSpiderEntity;
import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import com.firstbober.larpcraft.mobs.entity.EndermanEntity;
import com.firstbober.larpcraft.mobs.entity.SilverfishEntity;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.SmokeWorld;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Singleplayer checks for registry creation, enderman behaviour, mob drops, infested blocks and pearl use. */
@Environment(EnvType.CLIENT)
public final class MOBSGameplaySmoke {
    private static final String MOD_ID = "larpcraft-mobs";
    private static final String WORLD_DIR = "larpcraft-mobs-smoke";
    private static final long SEED = 20261221L;
    private static final long TIMEOUT_MS = 120_000L;
    private static final int FLOOR_Y = 100;
    private static final int RUNWAY_LENGTH = 36;
    private static final int HALF_WIDTH = 12;
    private static final int ANGER_WAIT_TICKS = 800;
    private static final int PICKUP_TIMEOUT_TICKS = 1000;
    private static final int[][] PICKUP_BLOCKS = {
        {-2, 1, 10}, {-2, 1, 13}, {1, 1, 10}, {1, 1, 13},
        {-2, 2, 10}, {-2, 2, 13}, {1, 2, 10}, {1, 2, 13},
        {-2, 3, 10}, {-2, 3, 13}, {1, 3, 10}, {1, 3, 13}
    };

    private enum Phase {NEUTRAL, STARE, ANGER, CAVE_SPIDER, INFESTED_BREAK, CALL_FOR_HELP, MERGE, PEARL, DONE}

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
    private static int phaseTicks;
    private static Phase phase = Phase.DONE;
    private static EndermanEntity enderman;
    private static boolean carryingObserved;
    private static boolean carriedDirtPlaced;
    private static int placedDirtCount;
    private static int stareStartAge = -1;
    private static boolean angerChecked;
    private static boolean angerExpired;
    private static SilverfishEntity helpCaller;
    private static int breakX;
    private static int breakY;
    private static int breakZ;
    private static int breakFishBefore;
    private static int breakDropsBefore;
    private static int helpX;
    private static int helpY;
    private static int helpZ;
    private static int helpFishBefore;
    private static int mergeX;
    private static int mergeZ;
    private static SilverfishEntity mergeFish;
    private static int pearlHealthBefore;
    private static double pearlStartZ;
    private static EnderPearlEntity pearl;
    /** The running game, for the hand-off to the next scenario; finish() is called from helpers without it. */
    private static Minecraft game;

    private MOBSGameplaySmoke() {
    }

    public static boolean started() {
        return active && !finished;
    }

    public static boolean isMiningInfestedBlock() {
        return started() && phase == Phase.INFESTED_BREAK;
    }

    public static void start(Minecraft client) {
        start(client, false);
    }

    public static void start(Minecraft client, boolean priorScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        MOBSGameplaySmoke.priorScenarioFailed = priorScenarioFailed;
        prepared = false;
        finished = false;
        phase = Phase.DONE;
        phaseTicks = 0;
        carryingObserved = false;
        carriedDirtPlaced = false;
        placedDirtCount = 0;
        stareStartAge = -1;
        angerChecked = false;
        angerExpired = false;
        helpCaller = null;
        pearl = null;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        METRICS.put("priorScenarioFailed", priorScenarioFailed);
        active = true;
        game = client;
        if (client.world == null) SmokeWorld.startSingleplayer(client, WORLD_DIR, "Larpcraft Mobs Smoke", SEED);
    }

    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + phase + " after " + phaseTicks + " ticks");
            finish();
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

        phaseTicks++;
        try {
            switch (phase) {
                case NEUTRAL -> tickNeutral(player);
                case STARE -> tickStare(world, player);
                case ANGER -> tickAnger(world, player);
                case CAVE_SPIDER -> checkCaveSpider(client, world);
                case INFESTED_BREAK -> tickInfestedBreak(client, world);
                case CALL_FOR_HELP -> tickCallForHelp(world, player);
                case MERGE -> tickMerge(world, player);
                case PEARL -> tickPearl(world, player);
                case DONE -> finish();
            }
        } catch (RuntimeException exception) {
            fail(phase + ": " + exception);
            finish();
        }
    }

    private static void prepare(World world, ClientPlayerEntity player) {
        prepared = true;
        int spawnX = world.getSpawnPos().x;
        baseX = spawnX + 32;
        baseZ = world.getSpawnPos().z;
        floorY = FLOOR_Y;
        SmokeWorld.buildRunway(world, baseX, baseZ, floorY, RUNWAY_LENGTH, HALF_WIDTH);
        world.setTime(18_000L);
        player.health = 1000;
        SmokeWorld.placeAt(player, baseX + 0.5, floorY + 1 + player.standingEyeHeight + 0.1, baseZ + 0.5);
        lookAway(player);

        enderman = spawn(world, "enderman", EndermanEntity.class, baseX + 0.5, floorY + 1.0, baseZ + 12.5);
        if (enderman == null) {
            finish();
            return;
        }
        METRICS.put("endermanId", EntityRegistry.getId(enderman));
        checkClose("endermanWidth", enderman.width, 0.6F, 0.001F);
        checkClose("endermanHeight", enderman.height, 2.9F, 0.001F);
        check("enderman health was " + enderman.health, enderman.health == 40);
        phase = Phase.NEUTRAL;
        phaseTicks = 0;
    }

    private static void tickNeutral(ClientPlayerEntity player) {
        lookAway(player);
        if (phaseTicks < 20) return;
        check("enderman became aggressive without a direct look", !enderman.isCreepy() && !enderman.hasBeenStaredAt());
        METRICS.put("neutralTicks", phaseTicks);
        phase = Phase.STARE;
        phaseTicks = 0;
    }

    private static void tickStare(World world, ClientPlayerEntity player) {
        aimAt(player, enderman.x, enderman.y + EndermanEntity.EYE_HEIGHT, enderman.z);
        if (enderman.hasBeenStaredAt() && stareStartAge < 0) stareStartAge = enderman.age;
        if (!enderman.isCreepy()) {
            if (phaseTicks > 12) {
                fail("enderman did not become creepy after a direct stare");
                phase = Phase.ANGER;
                phaseTicks = 0;
                preparePickupBlocks(world);
            }
            return;
        }

        int angerTicks = enderman.angerEndTick() - enderman.age;
        check("enderman anger duration was " + angerTicks, angerTicks >= 400 && angerTicks <= 780);
        check("enderman did not mark the direct stare", enderman.hasBeenStaredAt());
        int stareTicks = enderman.age - stareStartAge;
        check("enderman stare delay was " + stareTicks + " ticks instead of five",
            stareStartAge >= 0 && stareTicks == EndermanRules.AGGRO_DELAY);
        METRICS.put("angerTicks", angerTicks);
        METRICS.put("stareTicks", stareTicks);
        lookAway(player);

        ArrowEntity arrow = new ArrowEntity(world, player);
        arrow.setPosition(enderman.x, enderman.y + 1.0, enderman.z);
        world.spawnEntity(arrow);
        int health = enderman.health;
        double oldX = enderman.x;
        double oldY = enderman.y;
        double oldZ = enderman.z;
        boolean projectileHurt = enderman.damage(player, 1);
        arrow.dead = true;
        check("arrow damage hurt the enderman", !projectileHurt && enderman.health == health);
        check("arrow did not make the enderman teleport", squaredDistance(enderman.x - oldX, enderman.y - oldY, enderman.z - oldZ) > 0.25);
        METRICS.put("arrowHealthUnchanged", enderman.health == health);

        boolean teleported = enderman.teleport(baseX + 0.5, floorY + 5.0, baseZ + 18.5);
        check("enderman refused a clear fixture teleport", teleported);
        METRICS.put("explicitTeleport", teleported);
        enderman.setPosition(baseX + 0.5, floorY + 1.0, baseZ + 12.5);
        preparePickupBlocks(world);
        phase = Phase.ANGER;
        phaseTicks = 0;
    }

    private static void tickAnger(World world, ClientPlayerEntity player) {
        lookAway(player);
        enderman.setPosition(baseX + 0.5, floorY + 1.0, baseZ + 12.5);
        if (!carryingObserved && enderman.getCarriedBlock() == Block.DIRT.id) {
            carryingObserved = true;
            clearPickupBlocks(world);
            placeCarriedDirt(world);
            METRICS.put("pickedUpDirt", true);
        }
        if (phaseTicks >= ANGER_WAIT_TICKS && !angerChecked) {
            angerChecked = true;
            angerExpired = !enderman.isCreepy();
            check("enderman did not calm when its 20-39 second anger expired", angerExpired);
            METRICS.put("angerExpired", angerExpired);
        }
        if (phaseTicks >= PICKUP_TIMEOUT_TICKS && !carryingObserved) {
            fail("enderman did not pick up a dirt block within " + PICKUP_TIMEOUT_TICKS + " ticks");
            enderman.setCarriedBlock(Block.DIRT.id);
            carryingObserved = true;
            clearPickupBlocks(world);
            placeCarriedDirt(world);
        }
        if (!angerExpired || !carryingObserved) return;

        check("enderman failed to place its carried dirt block", carriedDirtPlaced);
        check("enderman placed " + placedDirtCount + " dirt blocks instead of one", placedDirtCount == 1);
        METRICS.put("placedDirt", placedDirtCount);

        enderman.setPosition(baseX + 0.5, floorY + 1.0, baseZ + 12.5);
        enderman.setCarriedBlock(Block.DIRT.id);
        int pearlDropsBefore = countItems(world, MobsFeature.enderPearl.id, enderman.x, enderman.y, enderman.z, 3.0);
        int dirtDropsBefore = countItems(world, Block.DIRT.id, enderman.x, enderman.y, enderman.z, 3.0);
        enderman.damage(null, 1000);
        int pearlDrops = countItems(world, MobsFeature.enderPearl.id, enderman.x, enderman.y, enderman.z, 3.0) - pearlDropsBefore;
        int dirtDrops = countItems(world, Block.DIRT.id, enderman.x, enderman.y, enderman.z, 3.0) - dirtDropsBefore;
        check("enderman dropped " + pearlDrops + " pearls instead of 0-1", pearlDrops >= 0 && pearlDrops <= 1);
        check("enderman did not drop its carried dirt", dirtDrops == 1);
        METRICS.put("endermanPearls", pearlDrops);
        METRICS.put("endermanDirt", dirtDrops);
        phase = Phase.CAVE_SPIDER;
        phaseTicks = 0;
    }

    private static void checkCaveSpider(Minecraft client, World world) {
        CaveSpiderEntity spider = spawn(world, "cave_spider", CaveSpiderEntity.class,
            baseX + 8.5, floorY + 1.0, baseZ + 7.5);
        if (spider == null) {
            finish();
            return;
        }
        checkClose("caveSpiderWidth", spider.width, 0.7F, 0.001F);
        checkClose("caveSpiderHeight", spider.height, 0.5F, 0.001F);
        check("cave spider health was " + spider.health, spider.health == 12);
        METRICS.put("caveSpiderId", EntityRegistry.getId(spider));

        int stringBefore = countItems(world, Item.STRING.id, spider.x, spider.y, spider.z, 3.0);
        int otherBefore = countOtherItems(world, Item.STRING.id, spider.x, spider.y, spider.z, 3.0);
        spider.damage(null, 1000);
        int stringDrops = countItems(world, Item.STRING.id, spider.x, spider.y, spider.z, 3.0) - stringBefore;
        int otherDrops = countOtherItems(world, Item.STRING.id, spider.x, spider.y, spider.z, 3.0) - otherBefore;
        check("cave spider dropped " + stringDrops + " string instead of 0-2", stringDrops >= 0 && stringDrops <= 2);
        check("cave spider dropped non-string items", otherDrops == 0);
        METRICS.put("caveSpiderString", stringDrops);
        phase = Phase.INFESTED_BREAK;
        phaseTicks = 0;

        InfestedBlock infestedStone = InfestedBlock.infested(Block.STONE);
        if (infestedStone == null) {
            fail("infested stone is not registered");
            finish();
            return;
        }
        breakX = baseX + 3;
        breakY = floorY + 1;
        breakZ = baseZ + 3;
        world.setBlock(breakX, breakY, breakZ, infestedStone.id);
        check("fixture did not place infested stone", world.getBlockId(breakX, breakY, breakZ) == infestedStone.id);
        breakFishBefore = countEntities(world, SilverfishEntity.class, breakX + 0.5, breakY, breakZ + 0.5, 2.0);
        breakDropsBefore = countItems(world, 0, breakX + 0.5, breakY, breakZ + 0.5, 2.0);
        client.interactionManager.attackBlock(breakX, breakY, breakZ, 1);
    }

    private static void tickInfestedBreak(Minecraft client, World world) {
        client.interactionManager.processBlockBreakingAction(breakX, breakY, breakZ, 1);
        if (world.getBlockId(breakX, breakY, breakZ) != 0) {
            if (phaseTicks > 40) {
                fail("hand mining infested stone took more than 40 ticks");
                phase = Phase.CALL_FOR_HELP;
                phaseTicks = 0;
                startCallForHelp(world, client.player);
            }
            return;
        }
        int released = countEntities(world, SilverfishEntity.class, breakX + 0.5, breakY, breakZ + 0.5, 2.0) - breakFishBefore;
        int drops = countItems(world, 0, breakX + 0.5, breakY, breakZ + 0.5, 2.0) - breakDropsBefore;
        check("infested stone broke in " + phaseTicks + " ticks instead of about 22.5", phaseTicks >= 18 && phaseTicks <= 30);
        check("infested stone released " + released + " silverfish instead of one", released == 1);
        check("infested stone dropped items without Silk Touch", drops == 0);
        METRICS.put("infestedBreakTicks", phaseTicks);
        METRICS.put("breakReleasedSilverfish", released);
        METRICS.put("breakDrops", drops);
        phase = Phase.CALL_FOR_HELP;
        phaseTicks = 0;
        startCallForHelp(world, client.player);
    }

    private static void startCallForHelp(World world, ClientPlayerEntity player) {
        InfestedBlock infestedStone = InfestedBlock.infested(Block.STONE);
        if (infestedStone == null) {
            fail("infested stone is not registered for silverfish call-for-help");
            return;
        }
        int fishX = baseX + 12;
        int fishZ = baseZ + 12;
        world.setBlock(fishX, floorY, fishZ, Block.BEDROCK.id);
        world.setBlock(fishX - 1, floorY + 1, fishZ, Block.BEDROCK.id);
        world.setBlock(fishX + 1, floorY + 1, fishZ, Block.BEDROCK.id);
        world.setBlock(fishX, floorY + 2, fishZ, Block.BEDROCK.id);
        world.setBlock(fishX, floorY + 1, fishZ - 1, Block.BEDROCK.id);
        world.setBlock(fishX, floorY + 1, fishZ + 1, Block.BEDROCK.id);
        helpCaller = spawn(world, "silverfish", SilverfishEntity.class,
            fishX + 0.5, floorY + 1.0, fishZ + 0.5);
        if (helpCaller == null) {
            finish();
            return;
        }
        checkClose("silverfishWidth", helpCaller.width, 0.4F, 0.001F);
        checkClose("silverfishHeight", helpCaller.height, 0.3F, 0.001F);
        check("silverfish health was " + helpCaller.health, helpCaller.health == 8);
        METRICS.put("silverfishId", EntityRegistry.getId(helpCaller));

        helpX = baseX + 18;
        helpY = floorY + 1;
        helpZ = baseZ + 15;
        world.setBlock(helpX, floorY, helpZ, Block.BEDROCK.id);
        world.setBlock(helpX, helpY, helpZ, infestedStone.id);
        helpFishBefore = countEntities(world, SilverfishEntity.class, helpX + 0.5, helpY, helpZ + 0.5, 2.0);
        check("silverfish did not accept player damage", helpCaller.damage(player, 1));
        METRICS.put("helpBlockDistance", "x=6,y=0,z=3");
    }

    private static void tickCallForHelp(World world, ClientPlayerEntity player) {
        if (phaseTicks < 25) {
            if (helpCaller != null && !helpCaller.dead) {
                helpCaller.setPosition(baseX + 12.5, floorY + 1.0, baseZ + 12.5);
                helpCaller.setPath(null);
            }
            return;
        }
        boolean removed = world.getBlockId(helpX, helpY, helpZ) == 0;
        int released = countEntities(world, SilverfishEntity.class, helpX + 0.5, helpY, helpZ + 0.5, 2.0) - helpFishBefore;
        check("silverfish call for help left the infested block", removed);
        check("silverfish call for help released " + released + " friends instead of one", released == 1);
        METRICS.put("helpReleasedSilverfish", released);
        for (Object value : world.entities) {
            if (value instanceof SilverfishEntity fish && !fish.dead
                && squaredDistance(fish.x - player.x, fish.y - player.y, fish.z - player.z) <= 16.0 * 16.0) {
                fish.dead = true;
            }
        }
        startMerge(world);
    }

    private static void startMerge(World world) {
        mergeX = baseX + 10;
        mergeZ = baseZ + 30;
        int mergeY = floorY + 1;
        world.setBlock(mergeX + 1, mergeY, mergeZ, Block.STONE.id);
        world.setBlock(mergeX - 1, mergeY, mergeZ, Block.STONE.id);
        world.setBlock(mergeX, mergeY + 1, mergeZ, Block.STONE.id);
        world.setBlock(mergeX, mergeY - 1, mergeZ, Block.STONE.id);
        world.setBlock(mergeX, mergeY, mergeZ + 1, Block.STONE.id);
        world.setBlock(mergeX, mergeY, mergeZ - 1, Block.STONE.id);
        mergeFish = spawn(world, "silverfish", SilverfishEntity.class,
            mergeX + 0.5, mergeY, mergeZ + 0.5);
        if (mergeFish == null) {
            finish();
            return;
        }
        phase = Phase.MERGE;
        phaseTicks = 0;
    }

    private static void tickMerge(World world, ClientPlayerEntity player) {
        if (!mergeFish.dead && phaseTicks <= 600) {
            mergeFish.setPosition(mergeX + 0.5, floorY + 1.0, mergeZ + 0.5);
            mergeFish.setPath(null);
            return;
        }
        InfestedBlock infestedStone = InfestedBlock.infested(Block.STONE);
        boolean merged = mergeFish.dead && infestedStone != null
            && (world.getBlockId(mergeX + 1, floorY + 1, mergeZ) == infestedStone.id
                || world.getBlockId(mergeX - 1, floorY + 1, mergeZ) == infestedStone.id
                || world.getBlockId(mergeX, floorY + 2, mergeZ) == infestedStone.id
                || world.getBlockId(mergeX, floorY, mergeZ) == infestedStone.id
                || world.getBlockId(mergeX, floorY + 1, mergeZ + 1) == infestedStone.id
                || world.getBlockId(mergeX, floorY + 1, mergeZ - 1) == infestedStone.id);
        check("idle silverfish did not merge into adjacent stone", merged);
        METRICS.put("silverfishMerged", merged);
        if (!merged) fail("silverfish merge did not occur within 600 ticks");
        player.setPositionAndAngles(baseX + 0.5, floorY + 1 + player.standingEyeHeight + 0.1, baseZ + 0.5, 0.0F, 0.0F);
        player.health = 1000;
        ItemStack stack = new ItemStack(MobsFeature.enderPearl, 1);
        pearlHealthBefore = player.health;
        pearlStartZ = player.z;
        MobsFeature.enderPearl.use(stack, world, player);
        check("pearl item did not consume one pearl", stack.count == 0);
        pearl = findPearl(world, player);
        check("pearl item did not spawn a tracked pearl", pearl != null);
        METRICS.put("pearlItemConsumed", stack.count == 0);
        METRICS.put("pearlSpawned", pearl != null);
        phase = Phase.PEARL;
        phaseTicks = 0;
    }

    private static void tickPearl(World world, ClientPlayerEntity player) {
        if (pearl != null && !pearl.dead) {
            if (phaseTicks > 100) fail("thrown pearl did not hit the fixture wall");
            return;
        }
        double travelled = player.z - pearlStartZ;
        int damage = pearlHealthBefore - player.health;
        check("pearl teleport moved the player only " + travelled + " blocks", travelled > 10.0);
        check("pearl teleport dealt " + damage + " damage instead of five", damage == 5);
        METRICS.put("pearlPlayerTravel", travelled);
        METRICS.put("pearlDamage", damage);
        finish();
    }


    private static void placeCarriedDirt(World world) {
        for (int attempt = 0; attempt < 64 && enderman.getCarriedBlock() == Block.DIRT.id; attempt++) {
            enderman.placeCarriedBlock();
        }
        placedDirtCount = countBlocks(world, Block.DIRT.id,
            baseX - 1, floorY + 1, baseZ + 11, baseX + 1, floorY + 2, baseZ + 13);
        carriedDirtPlaced = placedDirtCount == 1 && enderman.getCarriedBlock() == 0;
    }

    private static void preparePickupBlocks(World world) {
        for (int[] offset : PICKUP_BLOCKS) {
            world.setBlock(baseX + offset[0], floorY + offset[1], baseZ + offset[2], Block.DIRT.id);
        }
    }

    private static void clearPickupBlocks(World world) {
        for (int[] offset : PICKUP_BLOCKS) {
            int x = baseX + offset[0];
            int y = floorY + offset[1];
            int z = baseZ + offset[2];
            if (world.getBlockId(x, y, z) == Block.DIRT.id) world.setBlock(x, y, z, 0);
        }
    }

    private static <T extends Entity> T spawn(World world, String path, Class<T> type, double x, double y, double z) {
        String identifier = MOD_ID + ":" + path;
        Entity entity = EntityRegistry.create(identifier, world);
        if (entity == null || !type.isInstance(entity)) {
            fail("EntityRegistry did not create " + identifier + " as " + type.getSimpleName());
            return null;
        }
        String actualId = EntityRegistry.getId(entity);
        check(identifier + " resolved back to " + actualId, identifier.equals(actualId));
        entity.setPosition(x, y, z);
        if (!world.spawnEntity(entity)) {
            fail("World refused " + identifier + " at " + x + "," + y + "," + z);
            return null;
        }
        return type.cast(entity);
    }

    private static void aimAt(PlayerEntity player, double x, double y, double z) {
        double dx = x - player.x;
        double dy = y - (player.y + player.getEyeHeight());
        double dz = z - player.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
        float pitch = (float) (-Math.atan2(dy, horizontal) * 180.0 / Math.PI);
        player.setPositionAndAngles(player.x, player.y, player.z, yaw, pitch);
    }

    private static void lookAway(PlayerEntity player) {
        player.setPositionAndAngles(player.x, player.y, player.z, 180.0F, 0.0F);
    }

    private static EnderPearlEntity findPearl(World world, PlayerEntity owner) {
        for (Object value : world.entities) {
            if (value instanceof EnderPearlEntity candidate && !candidate.dead && candidate.getOwner() == owner) return candidate;
        }
        return null;
    }

    private static int countItems(World world, int itemId, double x, double y, double z, double radius) {
        int count = 0;
        for (Object value : world.entities) {
            if (value instanceof ItemEntity item && !item.dead && item.stack != null
                && (itemId == 0 || item.stack.itemId == itemId)
                && squaredDistance(item.x - x, item.y - y, item.z - z) <= radius * radius) {
                count += item.stack.count;
            }
        }
        return count;
    }

    private static int countOtherItems(World world, int expectedItemId, double x, double y, double z, double radius) {
        int count = 0;
        for (Object value : world.entities) {
            if (value instanceof ItemEntity item && !item.dead && item.stack != null && item.stack.itemId != expectedItemId
                && squaredDistance(item.x - x, item.y - y, item.z - z) <= radius * radius) count += item.stack.count;
        }
        return count;
    }

    private static int countEntities(World world, Class<? extends Entity> type, double x, double y, double z, double radius) {
        int count = 0;
        for (Object value : world.entities) {
            if (type.isInstance(value)) {
                Entity entity = (Entity) value;
                if (!entity.dead && squaredDistance(entity.x - x, entity.y - y, entity.z - z) <= radius * radius) count++;
            }
        }
        return count;
    }

    private static int countBlocks(World world, int id, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        int count = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (world.getBlockId(x, y, z) == id) count++;
                }
            }
        }
        return count;
    }

    private static double squaredDistance(double x, double y, double z) {
        return x * x + y * y + z * z;
    }

    private static void checkClose(String name, float actual, float expected, float tolerance) {
        METRICS.put(name, actual);
        check(name + " was " + actual + " instead of " + expected, Math.abs(actual - expected) <= tolerance);
    }

    private static void check(String reason, boolean passed) {
        if (!passed) fail(reason);
    }

    private static void fail(String reason) {
        FAILURES.add(reason);
    }

    private static void finish() {
        if (finished) return;
        finished = true;
        active = false;
        phase = Phase.DONE;
        boolean passed = FAILURES.isEmpty() && !priorScenarioFailed;
        if (passed) {
            SmokeChecks.LOGGER.info("LARPCRAFT-MOBS-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-MOBS-SMOKE: FAIL {} metrics={}", FAILURES, METRICS);
        }
        // The next loaded content scenario runs next; the last verdict carries this run's exit status.
        com.firstbober.larpcraft.smoke.client.ScenarioChain.next(game, "larpcraft-mobs", !passed);
    }
}
