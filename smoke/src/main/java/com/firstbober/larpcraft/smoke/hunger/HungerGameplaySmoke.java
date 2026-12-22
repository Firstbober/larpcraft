package com.firstbober.larpcraft.smoke.hunger;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodProperties;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.hunger.Eating;
import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerRules;
import com.firstbober.larpcraft.hunger.HungerServer;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.hunger.VanillaFoods;
import com.firstbober.larpcraft.hunger.client.HungerClient;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.SmokeWorld;
import com.firstbober.larpcraft.smoke.creative.CreativeGameplaySmoke;
import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.client.SprintClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleplayer hunger smoke: the client creates a world, and because that local world is the authority every
 * server rule of {@code larpcraft-hunger} is asserted on the real local player. Runs after sprint when selected,
 * then hands off to creative so the last gameplay verdict closes the process.
 *
 * <p>Every check sets the player up once after a world tick, lets the world tick on, and verifies at fixed tick
 * offsets. Intervals are shortened through {@link HungerConfig} and restored with the rest of the file's values.
 */
@Environment(EnvType.CLIENT)
public final class HungerGameplaySmoke {
    private static final String WORLD_DIR = "larpcraft-hunger-smoke";
    private static final String WORLD_NAME = "Larpcraft Hunger Smoke";
    private static final long SEED = 20261220L;
    private static final long TIMEOUT_MS = 240_000L;

    /** Non-default eat duration: long enough to see the untouched state one tick before completion. */
    private static final int EAT_TICKS = 8;
    /** Non-default regeneration and starvation interval. */
    private static final int SHORT_INTERVAL = 2;
    /** Peaceful adds one food per 10 ticks and one saturation per 20: exactly two and one fall in this window. */
    private static final int PEACEFUL_WINDOW_TICKS = 20;
    /** Vanilla ignores an equal or smaller damage inside this many ticks of the previous one. */
    private static final int HURT_WINDOW_TICKS = 12;
    private static final int MEASURED_SPRINT_TICKS = 3;
    private static final int RUNWAY = 16;
    private static final int HALF_WIDTH = 2;
    private static final float SPRINT_EXHAUSTION_TOLERANCE = 0.01F;
    private static final float TOLERANCE = 1.0E-4F;
    private static final int PEACEFUL = 0;
    private static final int EASY = 1;
    private static final int NORMAL = 2;
    private static final int HARD = 3;
    /** Difficulty, health before and after one starvation interval at food 0. */
    private static final int[][] STARVATION = {
        {PEACEFUL, 20, 20}, {EASY, 11, 10}, {EASY, 10, 10}, {NORMAL, 2, 1}, {NORMAL, 1, 1}, {HARD, 2, 1},
    };
    /** Difficulty, health and whether an elapsed starvation interval may damage. */
    private static final int[][] STARVATION_RULE = {
        {EASY, 11, 1}, {EASY, 10, 0}, {NORMAL, 2, 1}, {NORMAL, 1, 0}, {HARD, 1, 1}, {PEACEFUL, 10, 0},
    };

    /** Runs once when a check begins, after a world tick; false declines the check, for example when its jar is absent. */
    private interface Setup {
        boolean run(Minecraft client, ClientPlayerEntity player);
    }

    /** Runs on every later tick with the number of world ticks since the setup; true once the check is over. */
    private interface Verify {
        boolean run(Minecraft client, ClientPlayerEntity player, int tick);
    }

    private record Check(String name, Setup setup, Verify verify) {
    }

    private static final List<String> FAILURES = new ArrayList<>();
    private static final Map<String, Object> METRICS = new LinkedHashMap<>();

    private static List<Check> checks = List.of();
    private static int checkIndex;
    private static int caseTick;
    private static long deadline;
    private static boolean prepared;
    private static boolean finished;
    private static boolean sprintScenarioFailed;

    private static HungerConfig config;
    private static Float oldExhaustionMultiplier;
    private static Boolean oldNaturalRegeneration;
    private static Integer oldRegenMinFood;
    private static Integer oldRegenTicks;
    private static Boolean oldFastRegeneration;
    private static Integer oldFastRegenMinFood;
    private static Integer oldFastRegenTicks;
    private static Boolean oldStarvation;
    private static Integer oldStarvationTicks;
    private static Integer oldStarvationMinHealth;
    private static Integer oldEatTicks;
    private static int oldDifficulty;

    private static int baseX;
    private static int baseZ;
    private static int floorY;
    private static int cakeX;
    private static int cakeY;
    private static int cakeZ;

    /** What the eating check in progress expects: the stack it began with and the hand it must end with. */
    private static int eatingItem;
    private static int eatingCount;
    private static int foodBefore;
    private static float saturationBefore;
    private static int expectedFood;
    private static float expectedSaturation;
    private static int resultItem;
    private static int resultCount;
    private static boolean eatingScreenshot;

    private static int sprintTicks;
    private static double sprintDistance;
    private static double sprintPrevX;
    private static double sprintPrevZ;
    private static float sprintExhaustionBefore;

    private HungerGameplaySmoke() {
    }

    /** True while the scenario owns the client, so the pause menu stays closed. */
    public static boolean started() {
        return deadline != 0 && !finished;
    }

    /**
     * Starts the scenario in a fresh local world, the authority for every hunger rule. When both gameplay jars are
     * selected it follows the sprint scenario; {@code sprintScenarioFailed} fails the exit status of this process.
     */
    public static void start(Minecraft client, boolean sprintScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        prepared = false;
        finished = false;
        checkIndex = 0;
        caseTick = 0;
        HungerGameplaySmoke.sprintScenarioFailed = sprintScenarioFailed;
        config = HungerConfig.INSTANCE;
        if (config == null) {
            fail("HungerConfig.INSTANCE is null: GCAPI did not construct the hunger config");
            finish(client);
            return;
        }
        rememberSettings();
        oldDifficulty = client.options.difficulty;
        checks = buildChecks();
        METRICS.put("configuredEatTicks", EAT_TICKS);
        METRICS.put("configuredInterval", SHORT_INTERVAL);
        SmokeWorld.startSingleplayer(client, WORLD_DIR, WORLD_NAME, SEED);
    }

    /** Called once per client tick, after the local world has ticked. */
    public static void tick(Minecraft client) {
        if (finished) return;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + (prepared ? checkName() : "world creation"));
            finish(client);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;
        if (!prepared) {
            prepare(client, player);
            return;
        }
        if (checks.get(checkIndex).verify().run(client, player, ++caseTick)) {
            checkIndex++;
            caseTick = 0;
            startNext(client, player);
        }
    }

    // --- checks -------------------------------------------------------------------------------

    private static List<Check> buildChecks() {
        List<Check> checks = new ArrayList<>();
        checks.add(new Check("fresh", (client, player) -> true, HungerGameplaySmoke::verifyFresh));
        checks.add(new Check("nbt", HungerGameplaySmoke::setupNbt, (client, player, tick) -> true));
        checks.add(new Check("goldenApple", HungerGameplaySmoke::setupGoldenApple, HungerGameplaySmoke::verifyEating));
        checks.add(new Check("bread", HungerGameplaySmoke::setupBread, HungerGameplaySmoke::verifyEating));
        checks.add(new Check("cookie", HungerGameplaySmoke::setupCookie, HungerGameplaySmoke::verifyEating));
        checks.add(new Check("stew", HungerGameplaySmoke::setupStew, HungerGameplaySmoke::verifyEating));
        checks.add(new Check("hud", (client, player) -> {
            hungry(player, 7, 0.0F);
            return true;
        }, HungerGameplaySmoke::verifyHud));
        checks.add(new Check("cake", HungerGameplaySmoke::setupCake, HungerGameplaySmoke::verifyCake));
        checks.add(new Check("exhaustion", HungerGameplaySmoke::setupExhaustion, HungerGameplaySmoke::verifyExhaustion));
        checks.add(new Check("rules", HungerGameplaySmoke::setupRules, (client, player, tick) -> true));
        checks.add(new Check("fastRegeneration", HungerGameplaySmoke::setupFastRegeneration,
            HungerGameplaySmoke::verifyFastRegeneration));
        checks.add(new Check("fastRegenerationOff", HungerGameplaySmoke::setupFastRegenerationOff,
            HungerGameplaySmoke::verifyOrdinaryRegeneration));
        checks.add(new Check("regenMinFood", HungerGameplaySmoke::setupRegenMinFood, HungerGameplaySmoke::verifyRegenMinFood));
        checks.add(new Check("peacefulRegeneration", HungerGameplaySmoke::setupPeacefulRegeneration,
            HungerGameplaySmoke::verifyPeacefulRegeneration));
        for (int[] row : STARVATION) {
            checks.add(new Check("starvationDifficulty" + row[0] + "Health" + row[1], (client, player) -> {
                difficulty(client, row[0]);
                regeneration(false, false, 18, 80, 20, 10);
                starvation(true, SHORT_INTERVAL, -1);
                hungry(player, 0, 0.0F);
                player.health = row[1];
                return true;
            }, (client, player, tick) -> verifyStarvation(player, row, tick)));
        }
        checks.add(new Check("damageInterrupt", HungerGameplaySmoke::setupDamageInterrupt,
            HungerGameplaySmoke::verifyDamageInterrupt));
        checks.add(new Check("sprintGate", HungerGameplaySmoke::setupSprintGate, HungerGameplaySmoke::verifySprintGate));
        checks.add(new Check("starvationDeath", HungerGameplaySmoke::setupStarvationDeath,
            HungerGameplaySmoke::verifyStarvationDeath));
        return checks;
    }

    /** A new player is 20 / 5 / 0 / 0, and two authority ticks at the file's own settings leave it so. */
    private static boolean verifyFresh(Minecraft client, ClientPlayerEntity player, int tick) {
        if (tick < 2) return false;
        HungerState state = HungerState.get(player);
        METRICS.put("freshFood", state.food);
        METRICS.put("freshSaturation", state.saturation);
        METRICS.put("freshExhaustion", state.exhaustion);
        METRICS.put("freshTickTimer", state.tickTimer);
        if (!matches(state, 20, 5.0F, 0.0F, 0)) {
            fail("a fresh player had food " + state.food + ", saturation " + state.saturation + ", exhaustion "
                + state.exhaustion + ", timer " + state.tickTimer + ", expected 20 / 5 / 0 / 0");
        }
        configureSmokeSettings();
        difficulty(client, EASY);
        return true;
    }

    /** The four saved values leave through player.writeNbt and return through player.readNbt. */
    private static boolean setupNbt(Minecraft client, ClientPlayerEntity player) {
        HungerState state = hungry(player, 13, 3.25F);
        state.exhaustion = 2.5F;
        state.tickTimer = 17;
        NbtCompound saved = new NbtCompound();
        player.writeNbt(saved);
        state.food = 1;
        state.saturation = 0.0F;
        state.exhaustion = 0.0F;
        state.tickTimer = 0;
        player.readNbt(saved);
        HungerState restored = HungerState.get(player);
        boolean roundTripped = matches(restored, 13, 3.25F, 2.5F, 17);
        METRICS.put("nbtRoundTrip", roundTripped);
        if (!roundTripped) {
            fail("after writeNbt/readNbt the player had food " + restored.food + ", saturation " + restored.saturation
                + ", exhaustion " + restored.exhaustion + ", timer " + restored.tickTimer + ", expected 13 / 3.25 / 2.5 / 17");
        }
        hungry(player, 20, 5.0F);
        return true;
    }

    /** Ordinary food is refused at food 20; the golden apple is not, and is still consumed at eatTicks. */
    private static boolean setupGoldenApple(Minecraft client, ClientPlayerEntity player) {
        ItemStack apple = new ItemStack(Item.APPLE, 1);
        setHand(player, apple);
        hungry(player, 20, 5.0F);
        HungerClient.syntheticUseHeld = true;
        boolean begun = Eating.begin(player);
        Eating.cancel(player);
        boolean refused = !begun && !Eating.isEating(player) && apple.count == 1;
        METRICS.put("ordinaryFoodRefusedAtFull", refused);
        if (!refused) fail("an ordinary apple began eating at food 20");
        beginEating(player, 20, 5.0F, new ItemStack(Item.GOLDEN_APPLE, 1), 0, 0, false);
        return true;
    }

    private static boolean setupBread(Minecraft client, ClientPlayerEntity player) {
        beginEating(player, 10, 0.0F, new ItemStack(Item.BREAD, 2), Item.BREAD.id, 1, true);
        return true;
    }

    private static boolean setupCookie(Minecraft client, ClientPlayerEntity player) {
        beginEating(player, 5, 0.0F, new ItemStack(Item.COOKIE, 1), 0, 0, false);
        return true;
    }

    private static boolean setupStew(Minecraft client, ClientPlayerEntity player) {
        beginEating(player, 0, 0.0F, new ItemStack(Item.MUSHROOM_STEW, 1), Item.BOWL.id, 1, false);
        return true;
    }

    /**
     * Holds one food and starts eating it as the client does; the emulated right button stays held for the whole
     * use, because the client cancels an eat in progress the moment it is released.
     */
    private static void beginEating(ClientPlayerEntity player, int food, float saturation, ItemStack stack,
                                    int remainder, int remainderCount, boolean screenshot) {
        hungry(player, food, saturation);
        FoodProperties properties = FoodProperties.get(stack);
        if (properties == null) fail(checkName() + ": item " + stack.itemId + " is not registered as food");
        int nutrition = properties == null ? 0 : properties.nutrition();
        float saturationGain = properties == null ? 0.0F : properties.saturation();
        eatingItem = stack.itemId;
        eatingCount = stack.count;
        foodBefore = food;
        saturationBefore = saturation;
        expectedFood = Math.max(0, Math.min(20, food + nutrition));
        expectedSaturation = Math.max(0.0F, Math.min((float) expectedFood, saturation + saturationGain));
        resultItem = remainder;
        resultCount = remainderCount;
        eatingScreenshot = screenshot;
        setHand(player, stack);
        HungerClient.syntheticUseHeld = true;
        boolean begun = Eating.begin(player);
        METRICS.put(checkName() + "Began", begun);
        if (!begun) fail(checkName() + ": Eating.begin refused item " + stack.itemId + " at food " + food);
    }

    /** Nothing moves before eatTicks; at eatTicks the table value lands, the stack shrinks and the use ends. */
    private static boolean verifyEating(Minecraft client, ClientPlayerEntity player, int tick) {
        HungerState state = HungerState.get(player);
        if (eatingScreenshot && tick == EAT_TICKS / 2) {
            METRICS.put("eatingScreenshot", screenshot(client));
        }
        if (tick == EAT_TICKS - 1) {
            if (state.food != foodBefore || !close(state.saturation, saturationBefore)
                || !holding(player, eatingItem, eatingCount) || !Eating.isEating(player)) {
                fail(checkName() + ": state changed one tick before eatTicks (food " + state.food + ", saturation "
                    + state.saturation + ", hand " + hand(player) + ")");
            }
        }
        if (tick < EAT_TICKS) return false;
        if (state.food != expectedFood || !close(state.saturation, expectedSaturation)) {
            fail(checkName() + ": completion gave food " + state.food + " and saturation " + state.saturation
                + ", expected " + expectedFood + " and " + expectedSaturation);
        }
        if (!holding(player, resultItem, resultCount)) {
            fail(checkName() + ": the hand holds " + hand(player) + " after completion");
        }
        if (Eating.isEating(player)) fail(checkName() + ": still eating after eatTicks");
        METRICS.put(checkName() + "Food", state.food);
        METRICS.put(checkName() + "Saturation", state.saturation);
        METRICS.put(checkName() + "EatTick", tick);
        endEating(player);
        return true;
    }

    /** The food row is captured two ticks after the state was set, so the frame shows the new level. */
    private static boolean verifyHud(Minecraft client, ClientPlayerEntity player, int tick) {
        if (tick < 2) return false;
        METRICS.put("hudFood", HungerState.get(player).food);
        METRICS.put("hudScreenshot", screenshot(client));
        return true;
    }

    /** One slice is immediate: 2 food, 0.4 saturation and one step of the block, and nothing at food 20. */
    private static boolean setupCake(Minecraft client, ClientPlayerEntity player) {
        cakeX = baseX + 1;
        cakeY = floorY + 1;
        cakeZ = baseZ + 2;
        client.world.setBlock(cakeX, cakeY, cakeZ, Block.CAKE.id, 0);
        hungry(player, 10, 0.0F);
        Block.CAKE.onUse(client.world, cakeX, cakeY, cakeZ, player);
        return true;
    }

    private static boolean verifyCake(Minecraft client, ClientPlayerEntity player, int tick) {
        HungerState state = HungerState.get(player);
        int meta = client.world.getBlockMeta(cakeX, cakeY, cakeZ);
        if (state.food != 12 || !close(state.saturation, VanillaFoods.CAKE.saturation()) || meta != 1) {
            fail("one cake slice gave food " + state.food + ", saturation " + state.saturation + " and block meta "
                + meta + ", expected 12, " + VanillaFoods.CAKE.saturation() + " and 1");
        }
        METRICS.put("cakeSliceFood", state.food);
        state.food = 20;
        state.saturation = 0.0F;
        Block.CAKE.onUse(client.world, cakeX, cakeY, cakeZ, player);
        boolean refused = state.food == 20 && client.world.getBlockMeta(cakeX, cakeY, cakeZ) == 1;
        METRICS.put("cakeRefusedAtFull", refused);
        if (!refused) fail("a cake slice was eaten at food 20");
        client.world.setBlock(cakeX, cakeY, cakeZ, 0);
        return true;
    }

    /** Exhaustion of exactly 4 is kept; above 4 one saturation goes first, then one food, never in Peaceful. */
    private static boolean setupExhaustion(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, EASY);
        hungry(player, 12, 2.0F);
        HungerServer.PROVIDER.addExhaustion(player, 4.0F);
        if (!close(HungerState.get(player).exhaustion, 4.0F)) {
            fail("four exhaustion were recorded as " + HungerState.get(player).exhaustion);
        }
        return true;
    }

    private static boolean verifyExhaustion(Minecraft client, ClientPlayerEntity player, int tick) {
        HungerState state = HungerState.get(player);
        switch (tick) {
            case 1 -> {
                if (!close(state.saturation, 2.0F) || !close(state.exhaustion, 4.0F)) {
                    fail("exhaustion of exactly four caused a step: saturation " + state.saturation + ", exhaustion "
                        + state.exhaustion);
                }
                HungerServer.PROVIDER.addExhaustion(player, 0.01F);
            }
            case 2 -> {
                if (!close(state.saturation, 1.0F) || state.food != 12) {
                    fail("exhaustion above four removed saturation " + (2.0F - state.saturation) + " and food "
                        + (12 - state.food) + ", expected one saturation and no food");
                }
                METRICS.put("saturationAfterStep", state.saturation);
                hungry(player, 12, 0.0F);
                HungerServer.PROVIDER.addExhaustion(player, 4.01F);
            }
            case 3 -> {
                if (state.food != 11) fail("exhaustion above four at zero saturation left food " + state.food + ", expected 11");
                METRICS.put("foodAfterStep", state.food);
                difficulty(client, PEACEFUL);
                hungry(player, 12, 0.0F);
                HungerServer.PROVIDER.addExhaustion(player, 4.01F);
            }
            case 4 -> {
                if (state.food < 12) fail("exhaustion removed food in Peaceful: " + state.food);
                METRICS.put("peacefulFoodAfterStep", state.food);
                checkExhaustionArithmetic(player);
            }
            default -> {
                return true;
            }
        }
        return false;
    }

    /** The provider caps exhaustion at 40 and scales every amount once by the multiplier. */
    private static void checkExhaustionArithmetic(PlayerEntity player) {
        HungerState state = HungerState.get(player);
        state.exhaustion = 0.0F;
        HungerServer.PROVIDER.addExhaustion(player, 100.0F);
        boolean capped = close(state.exhaustion, 40.0F);
        METRICS.put("exhaustionCap", state.exhaustion);
        config.root.drain.exhaustionMultiplier = Float.valueOf(2.5F);
        state.exhaustion = 0.0F;
        HungerServer.PROVIDER.addExhaustion(player, 1.0F);
        boolean scaled = close(state.exhaustion, 2.5F);
        METRICS.put("exhaustionMultiplier2_5", state.exhaustion);
        config.root.drain.exhaustionMultiplier = Float.valueOf(1.0F);
        state.exhaustion = 0.0F;
        if (!capped) fail("exhaustion was capped at " + METRICS.get("exhaustionCap") + ", expected 40");
        if (!scaled) fail("multiplier 2.5 turned one exhaustion into " + METRICS.get("exhaustionMultiplier2_5"));
    }

    /** The pure rules: the eat gate, the clamps of a meal, and the starvation cutoffs. */
    private static boolean setupRules(Minecraft client, ClientPlayerEntity player) {
        HungerState state = new HungerState();
        boolean canEat = !HungerRules.canEat(state, false) && HungerRules.canEat(state, true);
        state.food = 19;
        canEat &= HungerRules.canEat(state, false);
        METRICS.put("canEatGate", canEat);
        if (!canEat) fail("canEat did not refuse ordinary food at 20, allow always-edible food at 20 and allow ordinary food at 19");

        state.food = 18;
        state.saturation = 5.0F;
        HungerRules.eat(state, 4, 2.4F);
        boolean clamped = state.food == 20 && close(state.saturation, 7.4F);
        HungerRules.eat(state, 8, 12.8F);
        clamped &= state.food == 20 && close(state.saturation, 20.0F);
        METRICS.put("eatClampsTo20", clamped);
        if (!clamped) fail("eat did not clamp food and saturation to 20 (saturation " + state.saturation + ")");

        boolean starves = true;
        for (int[] row : STARVATION_RULE) {
            starves &= HungerRules.starves(HungerConfig.settings(), row[0], row[1]) == (row[2] == 1);
        }
        config.root.starvation.starvation = Boolean.FALSE;
        starves &= !HungerRules.starves(HungerConfig.settings(), HARD, 20);
        config.root.starvation.starvation = Boolean.TRUE;
        config.root.starvation.starvationMinHealth = Integer.valueOf(10);
        starves &= !HungerRules.starves(HungerConfig.settings(), HARD, 10)
            && HungerRules.starves(HungerConfig.settings(), HARD, 11);
        config.root.starvation.starvationMinHealth = Integer.valueOf(-1);
        METRICS.put("starvationCutoffs", starves);
        if (!starves) fail("starves disagrees with the Easy >10 / Normal >1 / Hard >0 rule, starvation=false or starvationMinHealth=10");
        return true;
    }

    /** Hurt at food 20 with 3 saturation: each interval carries half a point and spends 3 saturation. */
    private static boolean setupFastRegeneration(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, EASY);
        regeneration(true, true, 14, SHORT_INTERVAL, 20, SHORT_INTERVAL);
        hungry(player, 20, 3.0F);
        player.health = 10;
        return true;
    }

    private static boolean verifyFastRegeneration(Minecraft client, ClientPlayerEntity player, int tick) {
        HungerState state = HungerState.get(player);
        if (tick <= SHORT_INTERVAL) {
            if (player.health != 10) fail("fast regeneration healed a whole point by tick " + tick + "; 3 saturation only carry half a point");
            return false;
        }
        if (tick < 2 * SHORT_INTERVAL + 1) return false;
        if (player.health != 11) fail("fast regeneration healed " + (player.health - 10) + " health in two intervals, expected 1");
        if (!close(state.exhaustion, 2.0F) || !close(state.saturation, 2.0F)) {
            fail("fast regeneration left exhaustion " + state.exhaustion + " and saturation " + state.saturation
                + ", expected 2.0 and 2.0: 3 spent per interval, one 4-point step");
        }
        METRICS.put("fastRegenHealth", player.health);
        METRICS.put("fastRegenExhaustion", state.exhaustion);
        return true;
    }

    private static boolean setupFastRegenerationOff(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, EASY);
        regeneration(true, false, 14, SHORT_INTERVAL, 20, SHORT_INTERVAL);
        hungry(player, 20, 3.0F);
        player.health = 10;
        return true;
    }

    /** The ordinary branch heals a whole point per interval and adds 6 exhaustion, whatever the saturation. */
    private static boolean verifyOrdinaryRegeneration(Minecraft client, ClientPlayerEntity player, int tick) {
        HungerState state = HungerState.get(player);
        if (tick == 1) {
            if (player.health != 10) fail(checkName() + ": healed one tick after setup, before the interval");
            return false;
        }
        if (tick < SHORT_INTERVAL) return false;
        if (player.health != 11) fail(checkName() + ": health is " + player.health + " at tick " + tick + ", expected one healed point");
        if (tick == SHORT_INTERVAL) return false;
        if (!close(state.exhaustion, 2.0F) || !close(state.saturation, 2.0F)) {
            fail(checkName() + ": exhaustion " + state.exhaustion + " and saturation " + state.saturation
                + " one tick after healing, expected 2.0 and 2.0: 6 exhaustion added, one 4-point step");
        }
        METRICS.put(checkName() + "Health", player.health);
        return true;
    }

    private static boolean setupRegenMinFood(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, EASY);
        regeneration(true, false, 14, SHORT_INTERVAL, 20, SHORT_INTERVAL);
        hungry(player, 13, 0.0F);
        player.health = 10;
        return true;
    }

    /** regenMinFood 14: nothing heals at food 13, and one point heals two ticks after the food reaches 14. */
    private static boolean verifyRegenMinFood(Minecraft client, ClientPlayerEntity player, int tick) {
        if (tick <= SHORT_INTERVAL + 1) {
            if (player.health != 10) fail("regeneration healed at food 13, below regenMinFood 14");
            if (tick == SHORT_INTERVAL + 1) hungry(player, 14, 0.0F);
            return false;
        }
        if (tick < 2 * SHORT_INTERVAL + 1) return false;
        if (player.health != 11) fail("regeneration at food 14 healed " + (player.health - 10) + " health two ticks in, expected 1");
        METRICS.put("regenMinFood14Health", player.health);
        return true;
    }

    private static boolean setupPeacefulRegeneration(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, PEACEFUL);
        regeneration(true, true, 18, 80, 20, 10);
        hungry(player, 0, 0.0F);
        player.health = 10;
        return true;
    }

    /** Any 20 ticks hold two food gains, one saturation gain and one healed point in Peaceful. */
    private static boolean verifyPeacefulRegeneration(Minecraft client, ClientPlayerEntity player, int tick) {
        if (tick < PEACEFUL_WINDOW_TICKS) return false;
        HungerState state = HungerState.get(player);
        METRICS.put("peacefulFood", state.food);
        METRICS.put("peacefulSaturation", state.saturation);
        METRICS.put("peacefulHealth", player.health);
        if (state.food != 2) fail("Peaceful added " + state.food + " food in 20 ticks, expected one every 10 ticks");
        if (!close(state.saturation, 1.0F)) fail("Peaceful added " + state.saturation + " saturation in 20 ticks, expected 1");
        if (!close(state.exhaustion, 0.0F)) fail("Peaceful regeneration charged " + state.exhaustion + " exhaustion, expected none");
        if (player.health != 11) {
            fail("Peaceful regenerated " + (player.health - 10) + " health in 20 ticks, expected exactly 1"
                + (player.health > 11 ? ": a second healing source is active" : ""));
        }
        return true;
    }

    /**
     * Rows without damage are read after vanilla's hurt window, where a damage could still have been ignored.
     * A damaging row ends on the first point it loses: with this short interval the next one follows before
     * the window closes.
     */
    private static boolean verifyStarvation(ClientPlayerEntity player, int[] row, int tick) {
        if (tick == 1 && player.health != row[1]) {
            fail("starvation damaged a player at difficulty " + row[0] + " before its interval");
        }
        if (player.health == row[2]) {
            if (row[1] != row[2] || tick >= HURT_WINDOW_TICKS) {
                METRICS.put(checkName() + "After", player.health);
                return true;
            }
        } else if (tick >= HURT_WINDOW_TICKS || player.health < row[2]) {
            fail("starvation at difficulty " + row[0] + " left health " + player.health + " from " + row[1] + ", expected " + row[2]);
        }
        return false;
    }

    private static boolean setupDamageInterrupt(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, EASY);
        regeneration(true, true, 18, 80, 20, 10);
        starvation(true, 80, -1);
        hungry(player, 20, 5.0F);
        player.health = 20;
        return true;
    }

    /**
     * Eating starts once vanilla's hurt window has passed; the damage lands one tick into the use and must
     * end it at once, with the apple untouched.
     */
    private static boolean verifyDamageInterrupt(Minecraft client, ClientPlayerEntity player, int tick) {
        if (tick < HURT_WINDOW_TICKS) return false;
        if (tick == HURT_WINDOW_TICKS) {
            beginEating(player, 10, 0.0F, new ItemStack(Item.APPLE, 1), 0, 0, false);
            return false;
        }
        if (tick == HURT_WINDOW_TICKS + 1) {
            SmokeAttacker attacker = new SmokeAttacker(client.world);
            attacker.setPositionAndAngles(player.x, player.y, player.z - 1.0, 0.0F, 0.0F);
            boolean damaged = player.damage(attacker, 1);
            boolean interrupted = damaged && !Eating.isEating(player);
            METRICS.put("damageInterruptedEating", interrupted);
            if (!damaged) fail("one damage did not hurt the player (health " + player.health + ")");
            if (!interrupted) fail("eating continued after damage");
            return false;
        }
        if (tick < HURT_WINDOW_TICKS + 3) return false;
        if (Eating.isEating(player) || HungerState.get(player).food != 10 || !holding(player, Item.APPLE.id, 1)) {
            fail("the interrupted apple was still eaten or eating resumed: food " + HungerState.get(player).food
                + ", hand " + hand(player));
        }
        endEating(player);
        player.health = 20;
        return true;
    }

    private static boolean setupSprintGate(Minecraft client, ClientPlayerEntity player) {
        if (!Features.isEnabled("larpcraft-sprint")) return false;
        if (SprintAccess.sprintKeyCode() < 0) {
            fail("the sprint key binding was not registered");
            return false;
        }
        player.releaseAllKeys();
        place(player);
        PlayerDataTracker.setSprinting(player, false);
        SprintAccess.hold();
        regeneration(false, false, 18, 80, 20, 10);
        difficulty(client, EASY);
        hungry(player, 6, 0.0F);
        sprintTicks = 0;
        sprintDistance = 0.0;
        player.updateKey(client.options.forwardKey.code, true);
        player.updateKey(SprintAccess.sprintKeyCode(), true);
        return true;
    }

    /** Food 6 cannot start a sprint at the default threshold and food 7 can; walking is free, sprinting is not. */
    private static boolean verifySprintGate(Minecraft client, ClientPlayerEntity player, int tick) {
        HungerState state = HungerState.get(player);
        boolean sprinting = PlayerDataTracker.isSprinting(player);
        if (tick == 1) {
            boolean refused = !sprinting;
            METRICS.put("sprintAtFood6", refused ? "refused" : "started");
            if (!refused) fail("sprint started at food 6 with a threshold of 6");
            if (!close(state.exhaustion, 0.0F)) fail("walking one tick at food 6 charged " + state.exhaustion + " exhaustion, expected 0");
            state.food = 7;
            return false;
        }
        if (sprintTicks == 0) {
            if (!sprinting) {
                if (tick < 9) return false;
                fail("sprint did not start at food 7 with a threshold of 6 while forward and sprint were held");
                return endSprintGate(client, player, state, false);
            }
            METRICS.put("sprintAtFood7", "started on tick " + tick);
            sprintExhaustionBefore = state.exhaustion;
        } else {
            sprintDistance += Math.hypot(player.x - sprintPrevX, player.z - sprintPrevZ);
        }
        sprintPrevX = player.x;
        sprintPrevZ = player.z;
        sprintTicks++;
        if (sprintTicks <= MEASURED_SPRINT_TICKS) return false;
        return endSprintGate(client, player, state, true);
    }

    /** Releases the keys; whole sprint ticks already behind the player are compared with the sprint jar's rate. */
    private static boolean endSprintGate(Minecraft client, ClientPlayerEntity player, HungerState state, boolean measure) {
        player.updateKey(client.options.forwardKey.code, false);
        player.updateKey(SprintAccess.sprintKeyCode(), false);
        SprintAccess.restore();
        if (measure) {
            float charged = state.exhaustion - sprintExhaustionBefore;
            float expected = (float) (sprintDistance * SprintAccess.exhaustionPerMetre());
            METRICS.put("sprintDistance", sprintDistance);
            METRICS.put("sprintExhaustion", charged);
            if (Math.abs(charged - expected) > SPRINT_EXHAUSTION_TOLERANCE) {
                fail("sprinting " + sprintDistance + " m charged " + charged + " exhaustion, expected " + expected);
            }
        }
        return true;
    }

    private static boolean setupStarvationDeath(Minecraft client, ClientPlayerEntity player) {
        difficulty(client, HARD);
        regeneration(false, false, 18, 80, 20, 10);
        starvation(true, SHORT_INTERVAL, -1);
        setHand(player, null);
        player.releaseAllKeys();
        HungerState state = hungry(player, 0, 3.25F);
        state.exhaustion = 2.5F;
        player.health = 1;
        return true;
    }

    /** Hard starves a one-health player to death; the death is marked starved and the attachment follows the real respawn. */
    private static boolean verifyStarvationDeath(Minecraft client, ClientPlayerEntity player, int tick) {
        // The earlier blow's hurt window must close before starvation can land.
        if (tick < HURT_WINDOW_TICKS) return false;
        boolean died = player.health <= 0;
        boolean starved = HungerState.get(player).starved;
        METRICS.put("starvedToDeath", died && starved);
        if (!died) fail("Hard starvation left health " + player.health + " from 1");
        if (!starved) fail("the starvation death was not marked starved");
        boolean copied;
        try {
            client.respawnPlayer(true, 0);
            copied = matches(HungerState.get(client.player), 0, 3.25F, 2.5F, 0);
        } catch (RuntimeException e) {
            copied = false;
            fail("respawnPlayer failed: " + e);
        }
        METRICS.put("respawnCopy", copied);
        if (!copied) {
            HungerState after = client.player == null ? null : HungerState.get(client.player);
            fail("the hunger attachment did not follow the respawn through PlayerData.copyTo: "
                + (after == null ? "no player" : "food " + after.food + ", saturation " + after.saturation
                + ", exhaustion " + after.exhaustion + ", timer " + after.tickTimer + ", expected 0 / 3.25 / 2.5 / 0"));
        }
        return true;
    }

    // --- world -------------------------------------------------------------------------------

    /** A stone strip with headroom above the spawn, like the sprint smoke's runway. */
    private static void prepare(Minecraft client, ClientPlayerEntity player) {
        prepared = true;
        World world = client.world;
        Vec3i spawn = world.getSpawnPos();
        baseX = spawn.x;
        baseZ = spawn.z;
        // High above any terrain, so no tree or hill reaches the strip's headroom.
        floorY = Math.max(SmokeWorld.spawnTopY(world, baseX, baseZ) + 3, 100);
        if (floorY < 1 || floorY + 5 >= 128) {
            fail("the strip height " + floorY + " is outside the world");
            finish(client);
            return;
        }
        SmokeWorld.buildRunway(world, baseX, baseZ, floorY, RUNWAY, HALF_WIDTH);
        place(player);
        startNext(client, player);
    }

    /** Drops the player onto the start of the strip from just above it, facing down it (+z). */
    private static void place(ClientPlayerEntity player) {
        SmokeWorld.placeAtRunwayStart(player, baseX, baseZ, floorY);
    }

    /** Begins the next check, passing over the ones their jar declines. */
    private static void startNext(Minecraft client, ClientPlayerEntity player) {
        while (checkIndex < checks.size()) {
            if (checks.get(checkIndex).setup().run(client, player)) return;
            METRICS.put(checkName(), "skipped");
            checkIndex++;
        }
        finish(client);
    }

    // --- plumbing ----------------------------------------------------------------------------

    /** The client copies its option into the local world before every world tick, so both carry the value. */
    private static void difficulty(Minecraft client, int value) {
        client.options.difficulty = value;
        client.world.difficulty = value;
    }

    /** Sets food and saturation and clears the accumulators, so a check starts from a known state. */
    private static HungerState hungry(PlayerEntity player, int food, float saturation) {
        HungerState state = HungerState.get(player);
        state.food = food;
        state.saturation = saturation;
        state.exhaustion = 0.0F;
        state.tickTimer = 0;
        state.regenCarry = 0.0F;
        return state;
    }

    private static void regeneration(boolean natural, boolean fast, int minFood, int ticks, int fastMinFood, int fastTicks) {
        config.root.regeneration.naturalRegeneration = Boolean.valueOf(natural);
        config.root.regeneration.fastRegeneration = Boolean.valueOf(fast);
        config.root.regeneration.regenMinFood = Integer.valueOf(minFood);
        config.root.regeneration.regenTicks = Integer.valueOf(ticks);
        config.root.regeneration.fastRegenMinFood = Integer.valueOf(fastMinFood);
        config.root.regeneration.fastRegenTicks = Integer.valueOf(fastTicks);
    }

    private static void starvation(boolean enabled, int ticks, int minHealth) {
        config.root.starvation.starvation = Boolean.valueOf(enabled);
        config.root.starvation.starvationTicks = Integer.valueOf(ticks);
        config.root.starvation.starvationMinHealth = Integer.valueOf(minHealth);
    }

    private static void configureSmokeSettings() {
        config.root.drain.exhaustionMultiplier = Float.valueOf(1.0F);
        regeneration(false, false, 18, 80, 20, 10);
        starvation(true, 80, -1);
        config.root.eating.eatTicks = Integer.valueOf(EAT_TICKS);
    }

    private static void rememberSettings() {
        oldExhaustionMultiplier = config.root.drain.exhaustionMultiplier;
        oldNaturalRegeneration = config.root.regeneration.naturalRegeneration;
        oldRegenMinFood = config.root.regeneration.regenMinFood;
        oldRegenTicks = config.root.regeneration.regenTicks;
        oldFastRegeneration = config.root.regeneration.fastRegeneration;
        oldFastRegenMinFood = config.root.regeneration.fastRegenMinFood;
        oldFastRegenTicks = config.root.regeneration.fastRegenTicks;
        oldStarvation = config.root.starvation.starvation;
        oldStarvationTicks = config.root.starvation.starvationTicks;
        oldStarvationMinHealth = config.root.starvation.starvationMinHealth;
        oldEatTicks = config.root.eating.eatTicks;
    }

    private static void restoreSettings() {
        if (oldEatTicks == null) return;
        config.root.drain.exhaustionMultiplier = oldExhaustionMultiplier;
        config.root.regeneration.naturalRegeneration = oldNaturalRegeneration;
        config.root.regeneration.regenMinFood = oldRegenMinFood;
        config.root.regeneration.regenTicks = oldRegenTicks;
        config.root.regeneration.fastRegeneration = oldFastRegeneration;
        config.root.regeneration.fastRegenMinFood = oldFastRegenMinFood;
        config.root.regeneration.fastRegenTicks = oldFastRegenTicks;
        config.root.starvation.starvation = oldStarvation;
        config.root.starvation.starvationTicks = oldStarvationTicks;
        config.root.starvation.starvationMinHealth = oldStarvationMinHealth;
        config.root.eating.eatTicks = oldEatTicks;
    }

    private static void endEating(PlayerEntity player) {
        HungerClient.syntheticUseHeld = false;
        Eating.cancel(player);
        setHand(player, null);
    }

    private static void setHand(PlayerEntity player, ItemStack stack) {
        player.inventory.main[player.inventory.selectedSlot] = stack;
    }

    /** Whether the held slot holds exactly count of the item; count 0 asks for an empty hand. */
    private static boolean holding(PlayerEntity player, int itemId, int count) {
        ItemStack stack = player.getHand();
        if (count == 0) return stack == null || stack.count <= 0;
        return stack != null && stack.itemId == itemId && stack.count == count;
    }

    private static String hand(PlayerEntity player) {
        ItemStack stack = player.getHand();
        return stack == null || stack.count <= 0 ? "nothing" : stack.itemId + " x" + stack.count;
    }

    private static String screenshot(Minecraft client) {
        return SmokeWorld.screenshot(client);
    }

    private static boolean matches(HungerState state, int food, float saturation, float exhaustion, int timer) {
        return state.food == food && close(state.saturation, saturation)
            && close(state.exhaustion, exhaustion) && state.tickTimer == timer;
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) < TOLERANCE;
    }

    private static String checkName() {
        return checks.get(checkIndex).name();
    }

    private static void fail(String reason) {
        FAILURES.add(reason);
    }

    private static void finish(Minecraft client) {
        if (finished) return;
        finished = true;
        HungerClient.syntheticUseHeld = false;
        if (client.player != null) {
            Eating.cancel(client.player);
            client.player.releaseAllKeys();
        }
        SprintAccess.restore();
        restoreSettings();
        client.options.difficulty = oldDifficulty;
        if (client.world != null) client.world.difficulty = oldDifficulty;
        if (sprintScenarioFailed) METRICS.put("sprintScenarioFailed", true);
        boolean passed = FAILURES.isEmpty();
        if (passed) {
            SmokeChecks.LOGGER.info("LARPCRAFT-HUNGER-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-HUNGER-SMOKE: FAIL {} metrics={}", FAILURES, METRICS);
        }
        if (Features.isEnabled("larpcraft-creative")) {
            CreativeGameplaySmoke.start(client, !passed || sprintScenarioFailed);
            return;
        }
        System.exit(passed && !sprintScenarioFailed ? 0 : 1);
    }

    /** Sprint jar access, kept apart so a run without that jar never links it. */
    private static final class SprintAccess {
        private static Boolean oldToggleSprint;
        private static Integer oldMinFoodToSprint;

        static int sprintKeyCode() {
            return SprintClient.sprintKey == null ? -1 : SprintClient.sprintKey.code;
        }

        static float exhaustionPerMetre() {
            return SprintConfig.sprintExhaustion();
        }

        /** Hold mode with the 26.4.1 threshold, restored by {@link #restore}. */
        static void hold() {
            oldToggleSprint = SprintConfig.INSTANCE.root.client.toggleSprint;
            oldMinFoodToSprint = SprintConfig.INSTANCE.root.gameplay.minFoodToSprint;
            SprintConfig.INSTANCE.root.client.toggleSprint = Boolean.FALSE;
            SprintConfig.INSTANCE.root.gameplay.minFoodToSprint = Integer.valueOf(6);
        }

        static void restore() {
            if (oldMinFoodToSprint == null) return;
            SprintConfig.INSTANCE.root.client.toggleSprint = oldToggleSprint;
            SprintConfig.INSTANCE.root.gameplay.minFoodToSprint = oldMinFoodToSprint;
            oldMinFoodToSprint = null;
        }
    }

    /** A damage source without behaviour, placed behind the player so the knockback runs down the strip. */
    private static final class SmokeAttacker extends LivingEntity {
        private SmokeAttacker(World world) {
            super(world);
        }

        @Override
        protected void initDataTracker() {
        }
    }
}
