package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodState;
import com.firstbober.larpcraft.core.GameMode;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.smoke.creative.CreativeGameplaySmoke;
import com.firstbober.larpcraft.smoke.hunger.HungerGameplaySmoke;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.client.SprintClient;
import net.danygames2014.modmenu.ModMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Singleplayer gameplay smoke: the client creates a world, walks and sprints on a runway it builds at spawn,
 * and asserts what 26.4.1 sprinting promises. Runs after the title-screen check of {@code gradle smokeClient}
 * when {@code LARPCRAFT_SMOKE_GAMEPLAY} is set, then hands off to hunger and creative when those jars are selected.
 *
 * <p>b1.7.3 singleplayer has no server thread: the client's own world is the authoritative one, so every
 * "server-side" rule of a feature runs here too. The fixed-food provider is installed only for the explicit
 * {@code LARPCRAFT_SMOKE_FOOD=true} fixture run; with {@code larpcraft-hunger} installed the food gate sets that
 * jar's real state instead. It hands over to {@link HungerGameplaySmoke}, then creative, whose final verdict
 * and exit status close the process.
 */
@Environment(EnvType.CLIENT)
public final class GameplaySmoke {
    /** 26.4.1 values the assertions use. */
    private static final float SPRINT_EXHAUSTION_PER_METRE = 0.1F;
    private static final float SPRINT_JUMP_EXHAUSTION = 0.2F;
    private static final float NORMAL_FOV = 70.0F;
    private static final float SPRINT_FOV = NORMAL_FOV * 1.15F;

    private static final String WORLD_DIR = "larpcraft-smoke";
    private static final String WORLD_NAME = "Larpcraft Smoke";
    private static final long SEED = 20261219L;
    private static final long TIMEOUT_MS = 240_000L;

    private static final int RUNWAY = 44;
    private static final int HALF_WIDTH = 2;
    private static final int PHASE_TICKS = 40;
    private static final int MEASURE_TICKS = 20;

    private static final List<String> FAILURES = new ArrayList<>();
    private static final List<String> METRICS = new ArrayList<>();

    /** Stands in for the hunger jar: a controllable food level and a record of every charge. */
    public static final FoodState.Provider FOOD = new FoodState.Provider() {
        @Override
        public int foodLevel(PlayerEntity player) {
            return food;
        }

        @Override
        public void addExhaustion(PlayerEntity player, float amount) {
            exhaustion += amount;
            charges++;
        }
    };

    static volatile int food = 20;
    static float exhaustion;
    static int charges;

    private enum Phase {
        CONFIG_SCREEN, WAIT_WORLD, REST, WALK, SPRINT, JUMP, FORWARD_STOP, DOUBLE_TAP, HOLD_STOP, TOGGLE,
        DOUBLE_TAP_DISABLED, GATE, COLLISION, NBT
    }

    private static Phase phase = Phase.CONFIG_SCREEN;
    private static Phase afterRest = Phase.WALK;
    private static int ticksInPhase;
    private static int restTicks;
    private static long deadline;

    private static double startX, startY, startZ;
    private static double prevX, prevZ;
    private static double phaseDistance, steadyDistance;
    private static int measureTicks;
    private static double walkSpeed, sprintSpeed;
    private static float exhaustionBeforeJump;
    private static double jumpDistance;
    private static int wallTick;
    private static boolean gateDifficultyPinned;
    private static boolean finished;

    private GameplaySmoke() {
    }

    /** True once the gameplay part has taken over from the title-screen check. */
    public static boolean started() {
        return deadline != 0 && !finished;
    }

    /** Opens the same sprint configuration screen as the Mods menu. */
    public static void start(Minecraft client) {
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        Screen configScreen = ModMenu.getConfigScreen("larpcraft-sprint", client.currentScreen);
        if (configScreen == null) {
            finish(client, List.of("ModMenu did not supply the sprint config screen"));
            return;
        }
        client.setScreen(configScreen);
    }

    private static void startWorld(Minecraft client) {
        METRICS.add("configScreenshot=" + SmokeWorld.screenshot(client));
        phase = Phase.WAIT_WORLD;
        SmokeWorld.startSingleplayer(client, WORLD_DIR, WORLD_NAME, SEED);
    }

    /** Called once per client tick after the world tick. */
    public static void tick(Minecraft client) {
        if (finished || phase == Phase.WAIT_WORLD && (client.world == null || client.player == null)) {
            checkDeadline(client);
            return;
        }
        checkDeadline(client);
        if (finished) return;
        if (phase == Phase.CONFIG_SCREEN) {
            if (++ticksInPhase == 10) startWorld(client);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (phase == Phase.WAIT_WORLD) {
            prepare(client, player);
            return;
        }
        double distance = Math.hypot(player.x - prevX, player.z - prevZ);
        prevX = player.x;
        prevZ = player.z;
        ticksInPhase++;
        try {
            switch (phase) {
                case REST -> rest(client, player, distance);
                case WALK -> walk(client, distance);
                case SPRINT -> sprint(client, player, distance);
                case JUMP -> jump(client, player, distance);
                case FORWARD_STOP -> forwardStop(client, player);
                case DOUBLE_TAP -> doubleTap(client, player);
                case HOLD_STOP -> holdStop(client, player, distance);
                case TOGGLE -> toggle(client, player);
                case DOUBLE_TAP_DISABLED -> doubleTapDisabled(client, player);
                case GATE -> gate(client, player);
                case COLLISION -> collision(client, player, distance);
                case NBT -> nbt(client, player);
            }
        } catch (ReflectiveOperationException e) {
            finish(client, List.of("reflection failed: " + e));
        }
    }

    private static void checkDeadline(Minecraft client) {
        if (!finished && deadline != 0 && System.currentTimeMillis() > deadline) {
            finish(client, List.of("timeout in phase " + phase));
        }
    }

    // --- world -------------------------------------------------------------------------------

    private static void prepare(Minecraft client, ClientPlayerEntity player) {
        World world = client.world;
        world.difficulty = 0;
        Vec3i spawn = world.getSpawnPos();
        int floorY = SmokeWorld.spawnTopY(world, spawn.x, spawn.z) + 3;
        if (floorY < 1 || floorY + 5 >= 128) {
            finish(client, List.of("runway height is outside the world: " + floorY));
            return;
        }
        SmokeWorld.buildRunway(world, spawn.x, spawn.z, floorY, RUNWAY, HALF_WIDTH);
        if (!SmokeWorld.runwayMatches(world, spawn.x, spawn.z, floorY, RUNWAY, HALF_WIDTH)) {
            finish(client, List.of("runway placement did not match the requested floor, clearance, and end wall"));
            return;
        }
        startX = spawn.x + 0.5;
        startY = floorY + 1 + player.standingEyeHeight + 0.1;
        startZ = spawn.z + 0.5;
        if (SprintClient.sprintKey == null) {
            fail("sprint key binding was not registered");
        } else if (SprintClient.sprintKey.code != 29) {
            fail("sprint key defaults to " + SprintClient.sprintKey.code + ", expected Left Control (29)");
        } else if (!inControls(client, SprintClient.sprintKey)) {
            fail("sprint key is not listed in Controls");
        }
        configureSmokeSettings();
        if (foodFixtureRequested() && !Features.isEnabled("larpcraft-hunger") && !FoodState.isInstalled()) {
            finish(client, List.of("LARPCRAFT_SMOKE_FOOD=true but the food fixture provider was not installed"));
            return;
        }
        place(player);
        restThen(client, Phase.WALK);
    }


    private static void configureSmokeSettings() {
        SprintConfig config = SprintConfig.INSTANCE;
        config.root.client.toggleSprint = Boolean.FALSE;
        config.root.client.doubleTapWindow = Integer.valueOf(7);
        config.root.client.fovEffectScale = Float.valueOf(1.0F);
        config.root.gameplay.minFoodToSprint = FoodState.isInstalled() ? 6 : 20;
        config.root.gameplay.sprintExhaustion = Float.valueOf(SPRINT_EXHAUSTION_PER_METRE);
        config.root.gameplay.sprintJumpExhaustion = Float.valueOf(SPRINT_JUMP_EXHAUSTION);
        METRICS.add("minFoodToSprint=" + SprintConfig.minFoodToSprint());
    }

    private static boolean inControls(Minecraft client, KeyBinding key) {
        for (KeyBinding binding : client.options.allKeys) {
            if (binding == key) return true;
        }
        return false;
    }

    /** Puts the player at the start of the runway, facing down it (+z), at rest. */
    private static void place(ClientPlayerEntity player) {
        SmokeWorld.placeAt(player, startX, startY, startZ);
        prevX = player.x;
        prevZ = player.z;
    }

    // --- phases ------------------------------------------------------------------------------

    private static void rest(Minecraft client, ClientPlayerEntity player, double distance) {
        restTicks = player.onGround && distance < 1.0E-4 ? restTicks + 1 : 0;
        if (restTicks >= 3) {
            enter(client, afterRest);
        } else if (ticksInPhase > 80) {
            finish(client, List.of("player never came to rest before " + afterRest
                + " (y=" + player.y + ", onGround=" + player.onGround + ", last horizontal step=" + distance + ")"));
        }
    }

    private static void walk(Minecraft client, double distance) {
        measure(distance);
        if (measureTicks == PHASE_TICKS) {
            release(client);
            walkSpeed = steadyDistance / MEASURE_TICKS;
            METRICS.add("walk=" + walkSpeed);
            if (walkSpeed <= 0.0) fail("forward input did not move the player");
            restThen(client, Phase.SPRINT);
        }
    }

    private static void sprint(Minecraft client, ClientPlayerEntity player, double distance) throws ReflectiveOperationException {
        if (!sprinting(player)) fail("sprint flag not set on sprint tick " + ticksInPhase);
        measure(distance);
        if (measureTicks == 15) {
            METRICS.add("screenshot=" + SmokeWorld.screenshot(client));
        }
        if (measureTicks == 20) {
            float fov = currentFov(client);
            METRICS.add("fov=" + fov);
            if (Math.abs(fov - SPRINT_FOV) > 0.01F) fail("sprinting FOV is " + fov + ", expected " + SPRINT_FOV);
        }
        if (measureTicks == 25) {
            SprintConfig.INSTANCE.root.client.fovEffectScale = Float.valueOf(0.0F);
        }
        if (measureTicks == 26) {
            float fov = currentFov(client);
            METRICS.add("fovScaleZero=" + fov);
            if (Math.abs(fov - NORMAL_FOV) > 0.01F) fail("FOV effect scale 0 produced " + fov + ", expected " + NORMAL_FOV);
            SprintConfig.INSTANCE.root.client.fovEffectScale = Float.valueOf(1.0F);
        }
        if (measureTicks == PHASE_TICKS) {
            release(client);
            sprintSpeed = steadyDistance / MEASURE_TICKS;
            double ratio = sprintSpeed / walkSpeed;
            METRICS.add("sprint=" + sprintSpeed);
            METRICS.add("ratio=" + ratio);
            if (ratio < 1.27 || ratio > 1.33) fail("sprint/walk speed ratio is " + ratio + ", expected 1.30");
            if (usesStandInFood()) {
                double expected = phaseDistance * SprintConfig.sprintExhaustion();
                METRICS.add("distance=" + phaseDistance);
                METRICS.add("exhaustion=" + exhaustion);
                if (Math.abs(exhaustion - expected) > 0.02) fail("sprint exhaustion " + exhaustion + ", expected " + expected);
                if (charges != PHASE_TICKS) fail("exhaustion was charged " + charges + " times, expected one per on-ground tick");
            }
            restThen(client, Phase.JUMP);
        }
    }

    private static void jump(Minecraft client, ClientPlayerEntity player, double distance) {
        if (ticksInPhase <= 11 && !sprinting(player)) fail("sprint flag lost before the jump on tick " + ticksInPhase);
        if (ticksInPhase == 8) {
            exhaustionBeforeJump = exhaustion;
            key(client, client.options.jumpKey.code, true);
        }
        if (ticksInPhase == 9) {
            key(client, client.options.jumpKey.code, false);
            jumpDistance = distance;
        }
        if (ticksInPhase == 12) {
            key(client, client.options.forwardKey.code, false);
        }
        if (ticksInPhase == 14) {
            release(client);
            METRICS.add("jumpTickDistance=" + jumpDistance);
            if (jumpDistance < sprintSpeed * 1.4) fail("sprint jump moved " + jumpDistance + " on its first tick: no forward impulse");
            if (usesStandInFood()) {
                float charged = exhaustion - exhaustionBeforeJump;
                float expected = SprintConfig.sprintJumpExhaustion();
                METRICS.add("jumpExhaustion=" + charged);
                if (Math.abs(charged - expected) > 1.0E-4) fail("sprint jump charged " + charged + ", expected " + expected + " and nothing while airborne");
            }
            if (sprinting(player)) fail("sprint did not end when forward was released in the air");
            restThen(client, Phase.FORWARD_STOP);
        }
    }

    /** Two presses of forward inside the window start a sprint without the sprint key. */
    private static void doubleTap(Minecraft client, ClientPlayerEntity player) {
        switch (ticksInPhase) {
            case 1 -> key(client, client.options.forwardKey.code, true);
            case 2 -> key(client, client.options.forwardKey.code, false);
            case 4 -> key(client, client.options.forwardKey.code, true);
            case 5 -> {
                if (!sprinting(player)) fail("a forward double-tap did not start a sprint");
            }
            case 6 -> key(client, client.options.forwardKey.code, false);
            case 7 -> {
                if (sprinting(player)) fail("sprint did not end when forward was released after a double-tap");
                restThen(client, Phase.HOLD_STOP);
            }
            default -> {
            }
        }
    }

    private static void forwardStop(Minecraft client, ClientPlayerEntity player) {
        switch (ticksInPhase) {
            case 1 -> sprintKeys(client, true);
            case 2 -> {
                if (!sprinting(player)) fail("holding the sprint key with forward input did not start a sprint");
            }
            case 3 -> key(client, client.options.forwardKey.code, false);
            case 4 -> {
                if (sprinting(player)) fail("sprint continued after forward input was released on the ground");
                key(client, SprintClient.sprintKey.code, false);
                restThen(client, Phase.DOUBLE_TAP);
            }
            default -> {
            }
        }
    }

    private static void holdStop(Minecraft client, ClientPlayerEntity player, double distance) {
        switch (ticksInPhase) {
            case 1 -> sprintKeys(client, true);
            case 2 -> {
                if (!sprinting(player)) fail("hold mode did not start sprinting while the sprint key was held");
            }
            case 3 -> key(client, SprintClient.sprintKey.code, false);
            case 4 -> {
                if (sprinting(player)) fail("hold mode continued sprinting after the sprint key was released");
                if (distance <= 0.0) fail("forward movement stopped with the sprint key in hold mode");
                key(client, client.options.forwardKey.code, false);
                restThen(client, Phase.TOGGLE);
            }
            default -> {
            }
        }
    }

    private static void toggle(Minecraft client, ClientPlayerEntity player) {
        switch (ticksInPhase) {
            case 1 -> sprintKeys(client, true);
            case 2 -> {
                if (!sprinting(player)) fail("toggle mode did not start on the sprint-key press");
            }
            case 3 -> key(client, SprintClient.sprintKey.code, false);
            case 4 -> {
                if (!sprinting(player)) fail("toggle mode stopped when the sprint key was released");
            }
            case 5 -> key(client, SprintClient.sprintKey.code, true);
            case 6 -> {
                if (sprinting(player)) fail("toggle mode did not stop on the second sprint-key press");
                key(client, SprintClient.sprintKey.code, false);
                key(client, client.options.forwardKey.code, false);
                SprintConfig.INSTANCE.root.client.toggleSprint = Boolean.FALSE;
                restThen(client, Phase.DOUBLE_TAP_DISABLED);
            }
            default -> {
            }
        }
    }

    private static void doubleTapDisabled(Minecraft client, ClientPlayerEntity player) {
        switch (ticksInPhase) {
            case 1 -> key(client, client.options.forwardKey.code, true);
            case 2 -> key(client, client.options.forwardKey.code, false);
            case 4 -> key(client, client.options.forwardKey.code, true);
            case 5 -> {
                if (sprinting(player)) fail("a forward double-tap started sprinting when its window was disabled");
            }
            case 6 -> key(client, client.options.forwardKey.code, false);
            case 7 -> restThen(client, Phase.GATE);
            default -> {
            }
        }
    }

    /**
     * The food gate: with the default threshold of 6, food 6 cannot sprint and food 7 can. The fixture provider
     * and {@code larpcraft-hunger} both answer {@link FoodState}; the hunger jar's state is what the gate reads then.
     */
    private static void gate(Minecraft client, ClientPlayerEntity player) {
        if (!FoodState.isInstalled()) {
            restThen(client, Phase.COLLISION);
            return;
        }
        if (ticksInPhase == 1) pinGateDifficulty(client);
        switch (ticksInPhase) {
            case 1 -> {
                setSmokeFood(player, 6);
                sprintKeys(client, true);
            }
            case 3, 6, 9 -> {
                if (sprinting(player)) fail("sprinted at food 6 with a threshold of 6");
            }
            case 10 -> setSmokeFood(player, 7);
            case 12 -> {
                if (!sprinting(player)) fail("did not sprint at food 7 with a threshold of 6 while the sprint key was held");
            }
            case 13 -> setSmokeFood(player, 0);
            case 14 -> {
                if (sprinting(player)) fail("sprint did not end at zero food with a threshold of six");
                Abilities.get(player).setMayFly(true);
            }
            case 15 -> {
                if (!sprinting(player)) fail("mayFly did not bypass the food gate");
                Abilities.get(player).setMayFly(false);
                SprintConfig.INSTANCE.root.gameplay.minFoodToSprint = 0;
            }
            case 16 -> {
                if (!sprinting(player)) fail("threshold zero did not allow sprinting at zero food");
                release(client);
                SprintConfig.INSTANCE.root.gameplay.minFoodToSprint = 6;
                restoreGateDifficulty(client);
                setSmokeFood(player, 20);
                restThen(client, Phase.COLLISION);
            }
            default -> {
            }
        }
    }

    /** Sprinting into the wall at the end of the runway ends the sprint. */
    private static void collision(Minecraft client, ClientPlayerEntity player, double distance) {
        if (ticksInPhase == 1) {
            place(player);
            sprintKeys(client, true);
        } else {
            phaseDistance += distance;
        }
        if (player.horizontalCollision && wallTick == 0) {
            wallTick = ticksInPhase;
        }
        if (wallTick > 0 && ticksInPhase >= wallTick + 2) {
            release(client);
            METRICS.add("wallDistance=" + phaseDistance);
            if (sprinting(player)) fail("sprint continued after running into a wall");
            if (phaseDistance < RUNWAY - 3) fail("stopped short of the wall after " + phaseDistance + " blocks");
            verifyMeleeSprintClear(player);
            enter(client, Phase.NBT);
        } else if (ticksInPhase > 200) {
            finish(client, List.of("never reached the wall at the end of the runway"));
        }
    }

    /** Larpcraft player data is saved with the player and read back. */
    private static void nbt(Minecraft client, ClientPlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        if (abilities.gameMode() != GameMode.SURVIVAL) fail("a fresh player is not in SURVIVAL");
        NbtCompound saved = new NbtCompound();
        abilities.setGameMode(GameMode.CREATIVE);
        abilities.setMayFly(true);
        player.writeNbt(saved);
        abilities.setGameMode(GameMode.SURVIVAL);
        abilities.setMayFly(false);
        player.readNbt(saved);
        Abilities restored = Abilities.get(player);
        if (restored.gameMode() != GameMode.CREATIVE || !restored.mayFly()) fail("abilities did not survive an NBT round trip");
        String stored = saved.getCompound("larpcraft").getCompound("abilities").getString("gameMode");
        if (!"CREATIVE".equals(stored)) fail("abilities are not saved under larpcraft/abilities (found '" + stored + "')");
        finish(client, new ArrayList<>());
    }

    // --- plumbing ----------------------------------------------------------------------------

    private static void verifyMeleeSprintClear(ClientPlayerEntity player) {
        SmokeLivingTarget hit = new SmokeLivingTarget(player.world);
        hit.setPositionAndAngles(player.x + 1.0, player.y, player.z, 0.0F, 0.0F);
        PlayerDataTracker.setSprinting(player, true);
        player.attack(hit);
        if (sprinting(player)) fail("a successful knockback hit did not clear sprint");
        else METRICS.add("meleeKnockbackClearsSprint=true");

        SmokeLivingTarget rejected = new SmokeLivingTarget(player.world);
        rejected.health = 0;
        rejected.setPositionAndAngles(player.x + 1.0, player.y, player.z, 0.0F, 0.0F);
        PlayerDataTracker.setSprinting(player, true);
        player.attack(rejected);
        if (!sprinting(player)) fail("a rejected melee hit cleared sprint without knockback");
        else METRICS.add("meleeRejectedHitPreservesSprint=true");
        PlayerDataTracker.setSprinting(player, false);
    }

    /** Sets the food the sprint gate reads: the real hunger state, or the fixture's stand-in level. */
    private static void setSmokeFood(ClientPlayerEntity player, int value) {
        if (Features.isEnabled("larpcraft-hunger")) HungerState.get(player).food = value;
        else food = value;
    }

    /** Hunger's Peaceful regeneration would raise food 6 to 7 inside the gate; Easy keeps the set values still. */
    private static void pinGateDifficulty(Minecraft client) {
        if (Features.isEnabled("larpcraft-hunger") && client.options.difficulty == 0) {
            gateDifficultyPinned = true;
            client.options.difficulty = 1;
        }
    }

    private static void restoreGateDifficulty(Minecraft client) {
        if (gateDifficultyPinned) client.options.difficulty = 0;
        gateDifficultyPinned = false;
    }

    private static boolean foodFixtureRequested() {
        return Boolean.parseBoolean(System.getenv("LARPCRAFT_SMOKE_FOOD"));
    }

    private static boolean usesStandInFood() {
        return foodFixtureRequested()
            && !Features.isEnabled("larpcraft-hunger")
            && FoodState.isInstalled();
    }

    private static boolean sprinting(Entity entity) {
        return PlayerDataTracker.isSprinting(entity);
    }

    private static void key(Minecraft client, int code, boolean down) {
        client.player.updateKey(code, down);
    }

    private static void sprintKeys(Minecraft client, boolean down) {
        key(client, client.options.forwardKey.code, down);
        key(client, SprintClient.sprintKey.code, down);
    }

    private static void release(Minecraft client) {
        key(client, client.options.forwardKey.code, false);
        key(client, client.options.jumpKey.code, false);
        key(client, SprintClient.sprintKey.code, false);
    }

    private static float currentFov(Minecraft client) throws ReflectiveOperationException {
        Method getFov = GameRenderer.class.getDeclaredMethod("getFov", float.class);
        getFov.setAccessible(true);
        return (Float) getFov.invoke(client.gameRenderer, 0.0F);
    }

    private static void measure(double distance) {
        phaseDistance += distance;
        measureTicks++;
        if (measureTicks > PHASE_TICKS - MEASURE_TICKS) {
            steadyDistance += distance;
        }
    }

    private static void restThen(Minecraft client, Phase next) {
        afterRest = next;
        enter(client, Phase.REST);
    }

    private static void enter(Minecraft client, Phase next) {
        phase = next;
        ticksInPhase = 0;
        restTicks = 0;
        phaseDistance = 0.0;
        steadyDistance = 0.0;
        measureTicks = 0;
        wallTick = 0;
        switch (next) {
            case WALK -> key(client, client.options.forwardKey.code, true);
            case TOGGLE -> SprintConfig.INSTANCE.root.client.toggleSprint = Boolean.TRUE;
            case DOUBLE_TAP_DISABLED -> SprintConfig.INSTANCE.root.client.doubleTapWindow = Integer.valueOf(0);
            case SPRINT -> {
                exhaustion = 0.0F;
                charges = 0;
                sprintKeys(client, true);
            }
            case JUMP -> sprintKeys(client, true);
            default -> {
            }
        }
    }

    private static void fail(String message) {
        FAILURES.add(message);
    }

    private static final class SmokeLivingTarget extends LivingEntity {
        private SmokeLivingTarget(World world) {
            super(world);
        }

        @Override
        protected void initDataTracker() {
        }
    }

    private static void finish(Minecraft client, List<String> extra) {
        finished = true;
        List<String> failures = new ArrayList<>(FAILURES);
        failures.addAll(extra);
        if (failures.isEmpty()) {
            SmokeChecks.LOGGER.info("LARPCRAFT-GAMEPLAY-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-GAMEPLAY-SMOKE: FAIL {} metrics={}", failures, METRICS);
        }
        if (Features.isEnabled("larpcraft-hunger")) {
            // The process ends with the hunger scenario; its verdict carries this run's exit status.
            HungerGameplaySmoke.start(client, !failures.isEmpty());
            return;
        }
        if (Features.isEnabled("larpcraft-creative")) {
            CreativeGameplaySmoke.start(client, !failures.isEmpty());
            return;
        }
        System.exit(failures.isEmpty() ? 0 : 1);
    }
}
