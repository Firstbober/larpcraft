package com.firstbober.larpcraft.smoke.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.Commands;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.GameMode;
import com.firstbober.larpcraft.creative.CreativeRules;
import com.firstbober.larpcraft.creative.GameModes;
import com.firstbober.larpcraft.creative.PickBlock;
import com.firstbober.larpcraft.creative.WorldDefaults;
import com.firstbober.larpcraft.creative.client.CreativeInventoryScreen;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import com.firstbober.larpcraft.smoke.client.BlocksGameplaySmoke;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Singleplayer creative smoke: the local world is the authority for modes, flight and inventory. */
@Environment(EnvType.CLIENT)
public final class CreativeGameplaySmoke {
    private static final String WORLD_DIR = "larpcraft-creative-smoke";
    private static final String WORLD_NAME = "Larpcraft Creative Smoke";
    private static final long SEED = 20261221L;
    private static final long TIMEOUT_MS = 240_000L;
    private static final int RUNWAY_LENGTH = 16;
    private static final int HALF_WIDTH = 2;
    private static final int CLEARANCE = 5;
    private static final int MAX_GROUND_TICKS = 80;
    private static final float TOLERANCE = 1.0E-4F;

    private enum Phase {
        WAIT_FOR_WORLD, WAIT_FOR_GROUND, CAPTURE_INVENTORY, CAPTURE_HUD, FIRST_JUMP_PRESS,
        FIRST_JUMP_RELEASE, SECOND_JUMP_PRESS, WAIT_FOR_FLIGHT, ASCEND, DESCEND, WAIT_FOR_LANDING, DONE
    }

    private static final List<String> FAILURES = new ArrayList<>();
    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    private static Phase phase = Phase.DONE;
    private static long deadline;
    private static int phaseTicks;
    private static int baseX;
    private static int baseZ;
    private static int floorY;
    private static int oldDifficulty;
    private static int flightFirstPressTick;
    private static int flightSecondPressTick;
    private static int flightTick;
    private static double flightStartY;
    private static double descentStartY;
    private static boolean prepared;
    private static boolean finished;
    private static Minecraft smokeClient;
    /** Wall-clock moments; a screenshot is only truthful after a frame was rendered for the state. */
    private static long worldReadyMs;
    private static long hudReadyMs;
    private static final long FRAME_SETTLE_MS = 1200L;

    private CreativeGameplaySmoke() {
    }

    public static boolean started() {
        return deadline != 0L && !finished;
    }

    /** Starts a dedicated fresh world after the selected sprint and hunger gameplay scenarios. */
    public static void start(Minecraft client, boolean priorScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        prepared = false;
        finished = false;
        phase = Phase.WAIT_FOR_WORLD;
        phaseTicks = 0;
        METRICS.put("priorScenarioFailed", priorScenarioFailed);
        smokeClient = client;
        if (priorScenarioFailed) fail("a preceding gameplay scenario failed");
        oldDifficulty = client.options.difficulty;
        client.setScreen(null);
        client.getWorldStorageSource().delete(WORLD_DIR);
        // Vanilla's world-creation screen installs the singleplayer manager before startGame calls setWorld.
        client.interactionManager = new SingleplayerInteractionManager(client);
        client.startGame(WORLD_DIR, WORLD_NAME, SEED);
        client.setScreen(null);
        client.paused = false;
    }

    /** Called once per client tick, after the local world has ticked. */
    public static void tick(Minecraft client) {
        if (finished) return;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out in " + phase);
            finish(client);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;
        if (!prepared) {
            prepare(client, player);
            return;
        }
        if (phase == Phase.FIRST_JUMP_PRESS || phase == Phase.FIRST_JUMP_RELEASE
            || phase == Phase.SECOND_JUMP_PRESS || phase == Phase.WAIT_FOR_FLIGHT) {
            flightTick++;
        }

        switch (phase) {
            case WAIT_FOR_GROUND -> waitForGround(client, player);
            case CAPTURE_INVENTORY -> captureInventory(client, player);
            case CAPTURE_HUD -> captureHud(client, player);
            case FIRST_JUMP_PRESS -> firstJumpPress(player);
            case FIRST_JUMP_RELEASE -> firstJumpRelease(client, player);
            case SECOND_JUMP_PRESS -> secondJumpPress(client, player);
            case WAIT_FOR_FLIGHT -> waitForFlight(client, player);
            case ASCEND -> ascend(player);
            case DESCEND -> descend(player);
            case WAIT_FOR_LANDING -> waitForLanding(client, player);
            default -> {
            }
        }
    }

    private static void prepare(Minecraft client, ClientPlayerEntity player) {
        prepared = true;
        World world = client.world;
        Vec3i spawn = world.getSpawnPos();
        world.getChunkFromPos(spawn.x, spawn.z);
        baseX = spawn.x;
        baseZ = spawn.z;
        floorY = Math.max(world.getTopY(baseX, baseZ) + 3, 100);
        if (floorY < 1 || floorY + CLEARANCE >= 128) {
            fail("platform height " + floorY + " is outside the world");
            finish(client);
            return;
        }
        for (int x = baseX - HALF_WIDTH; x <= baseX + HALF_WIDTH; x++) {
            for (int z = baseZ - 2; z <= baseZ + RUNWAY_LENGTH; z++) {
                world.setBlock(x, floorY, z, Block.STONE.id);
                for (int y = floorY + 1; y <= floorY + CLEARANCE; y++) {
                    world.setBlock(x, y, z, 0);
                }
            }
        }
        world.difficulty = 1;
        client.options.difficulty = 1;
        place(player);
        worldReadyMs = System.currentTimeMillis();
        phase = Phase.WAIT_FOR_GROUND;
        phaseTicks = 0;
        METRICS.put("platformY", floorY);
        METRICS.put("platformStone", world.getBlockId(baseX, floorY, baseZ) == Block.STONE.id);
    }

    private static void place(ClientPlayerEntity player) {
        player.velocityX = 0.0;
        player.velocityY = 0.0;
        player.velocityZ = 0.0;
        player.setPositionAndAngles(baseX + 0.5, floorY + 1 + player.standingEyeHeight + 0.1,
            baseZ + 0.5, 0.0F, 0.0F);
    }

    private static void waitForGround(Minecraft client, ClientPlayerEntity player) {
        if (!player.onGround) {
            if (++phaseTicks > MAX_GROUND_TICKS) {
                fail("player did not settle on the high stone platform (y=" + player.y + ", vy=" + player.velocityY
                    + ", onGround=" + player.onGround + ", screen=" + client.currentScreen + ", flying="
                    + Abilities.get(player).flying() + ")");
                finish(client);
            }
            return;
        }
        if (!METRICS.get("platformStone").equals(Boolean.TRUE)) fail("the requested platform was not placed");
        runGroundedChecks(client, player);
        phaseTicks = 0;
        flightTick = 0;
    }

    private static void runGroundedChecks(Minecraft client, ClientPlayerEntity player) {
        SmokeContext context = new SmokeContext(player, client.world);
        Abilities abilities = Abilities.get(player);
        boolean freshSurvival = abilities.gameMode() == GameMode.SURVIVAL && !abilities.invulnerable()
            && !abilities.flying() && !abilities.mayFly() && !abilities.instabuild() && abilities.mayBuild();
        METRICS.put("freshPlayerSurvivalWithoutPrivileges", freshSurvival);
        if (!freshSurvival) fail("a fresh player did not start in survival with only mayBuild enabled");

        boolean dispatched = Commands.dispatch("gamemode creative", context);
        boolean creativeFlags = dispatched && creativeFlags(player);
        METRICS.put("creativeCommandAppliedAllFlags", creativeFlags);
        if (!creativeFlags) fail("/gamemode creative did not set creative and all expected ability flags");

        int feedbackBeforeInvalid = context.messages.size();
        checkRejectedCommand(player, context, "gamemode unknown-smoke-mode", "unknownModeRejected");
        checkRejectedCommand(player, context, "gamemode adventure", "adventureRejected");
        checkRejectedCommand(player, context, "gamemode spectator", "spectatorRejected");
        checkRejectedCommand(player, context, "gamemode creative missing-smoke-player", "missingPlayerRejected");
        METRICS.put("invalidCommandFeedbackCount", context.messages.size() - feedbackBeforeInvalid);

        player.health = 20;
        boolean creativeDamage = player.damage(null, 4);
        boolean damageBlocked = !creativeDamage && close(player.health, 20.0F);
        METRICS.put("creativeDamageReturnedFalse", !creativeDamage);
        METRICS.put("creativeHealthAfterDamage", player.health);
        if (!damageBlocked) fail("creative damage returned true or lowered health");

        float creativeReach = client.interactionManager.getReachDistance();
        METRICS.put("creativeClientReach", creativeReach);
        if (!close(creativeReach, (float) CreativeRules.CREATIVE_REACH)) {
            fail("creative client reach was " + creativeReach + ", expected " + CreativeRules.CREATIVE_REACH);
        }

        testCreativeBreak(client, player);
        testCreativeUse(client, player);
        testCreativeInventory(client, player);
        testDefaultModeCommands(client, context, player);
        phase = Phase.CAPTURE_INVENTORY;
        phaseTicks = 0;
    }

    private static boolean creativeFlags(PlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        return abilities.gameMode() == GameMode.CREATIVE && abilities.mayFly() && abilities.instabuild()
            && abilities.invulnerable() && abilities.mayBuild() && !abilities.flying();
    }

    private static void checkRejectedCommand(PlayerEntity player, SmokeContext context, String command, String metric) {
        int messagesBefore = context.messages.size();
        boolean dispatched = Commands.dispatch(command, context);
        boolean unchanged = creativeFlags(player);
        boolean feedback = context.messages.size() == messagesBefore + 1;
        METRICS.put(metric, dispatched && unchanged && feedback);
        if (!dispatched || !unchanged || !feedback) {
            fail("" + command + " changed player mode or did not produce feedback");
        }
    }

    private static void testCreativeBreak(Minecraft client, PlayerEntity player) {
        int x = baseX + 1;
        int y = floorY + 1;
        int z = baseZ + 2;
        client.world.setBlock(x, y, z, Block.STONE.id);
        int dropsBefore = nearbyItemEntities(client.world, player);
        ((SingleplayerInteractionManager) client.interactionManager).attackBlock(x, y, z, 1);
        boolean removed = client.world.getBlockId(x, y, z) == 0;
        int dropsAfter = nearbyItemEntities(client.world, player);
        METRICS.put("creativeBlockRemovedImmediately", removed);
        METRICS.put("creativeBlockItemDrops", dropsAfter - dropsBefore);
        if (!removed || dropsAfter != dropsBefore) fail("creative stone attack was not immediate and drop-free");
    }

    private static int nearbyItemEntities(World world, PlayerEntity player) {
        int count = 0;
        for (Object value : world.getEntities()) {
            if (value instanceof ItemEntity item) {
                double dx = item.x - player.x;
                double dy = item.y - player.y;
                double dz = item.z - player.z;
                if (dx * dx + dy * dy + dz * dz <= 64.0) count++;
            }
        }
        return count;
    }

    private static void testCreativeUse(Minecraft client, PlayerEntity player) {
        ItemStack eggs = new ItemStack(Item.EGG, 2);
        player.inventory.main[player.inventory.selectedSlot] = eggs;
        client.interactionManager.interactItem(player, client.world, eggs);
        ItemStack afterEggUse = player.getHand();
        boolean stackPreserved = afterEggUse != null && afterEggUse.itemId == Item.EGG.id && afterEggUse.count == 2;
        METRICS.put("creativeItemUseCount", afterEggUse == null ? 0 : afterEggUse.count);
        if (!stackPreserved) fail("creative ItemStack.use consumed an egg");

        int x = baseX + 2;
        int y = floorY;
        int z = baseZ + 2;
        client.world.setBlock(x, y, z, Block.STONE.id);
        client.world.setBlock(x, y + 1, z, 0);
        ItemStack flintAndSteel = new ItemStack(Item.FLINT_AND_STEEL, 1);
        player.inventory.main[player.inventory.selectedSlot] = flintAndSteel;
        boolean used = client.interactionManager.interactBlock(player, client.world, flintAndSteel, x, y, z, 1);
        ItemStack afterUseOnBlock = player.getHand();
        boolean toolPreserved = afterUseOnBlock != null && afterUseOnBlock.itemId == Item.FLINT_AND_STEEL.id
            && afterUseOnBlock.count == 1 && afterUseOnBlock.getDamage() == 0;
        METRICS.put("creativeUseOnBlockApplied", used);
        METRICS.put("creativeToolDamage", afterUseOnBlock == null ? -1 : afterUseOnBlock.getDamage());
        METRICS.put("creativeToolCount", afterUseOnBlock == null ? 0 : afterUseOnBlock.count);
        if (!used || !toolPreserved) fail("creative ItemStack.useOnBlock consumed or damaged flint and steel");
        client.world.setBlock(x, y + 1, z, 0);
    }

    private static void testCreativeInventory(Minecraft client, PlayerEntity player) {
        CreativeInventoryScreen screen = new CreativeInventoryScreen(player);
        client.setScreen(screen);
        boolean opened = client.currentScreen instanceof CreativeInventoryScreen;
        METRICS.put("creativeInventoryOpened", opened);
        if (!opened) {
            fail("the creative inventory screen did not open");
            return;
        }

        int left = (screen.width - 232) / 2;
        int top = (screen.height - 236) / 2;
        screen.mouseClicked(left + 35 + 9, top + 34 + 9, 0);
        ItemStack cursor = player.inventory.getCursorStack();
        boolean catalogClicked = cursor != null && cursor.count > 0;
        METRICS.put("creativeCatalogCursorStack", catalogClicked ? cursor.itemId + "x" + cursor.count : "empty");
        if (!catalogClicked) {
            fail("clicking a creative catalog slot did not put a stack on the cursor");
            client.setScreen(null);
            return;
        }
        // A vanilla click swaps the slot's former content onto the cursor.
        screen.mouseClicked(left + 35 + 9, top + 209 + 9, 0);
        ItemStack landed = player.inventory.main[0];
        boolean landedInHotbar = landed != null && landed.itemId == cursor.itemId && landed.count == cursor.count;
        METRICS.put("creativeCatalogItemLandedInHotbar", landedInHotbar);
        if (!landedInHotbar) {
            fail("the catalog stack " + cursor.itemId + "x" + cursor.count + " did not land in hotbar slot 0: slot 0="
                + (landed == null ? "empty" : landed.itemId + "x" + landed.count));
        }
    }

    /** Screenshots wait for a rendered frame of the state they claim to show. */
    private static void captureInventory(Minecraft client, ClientPlayerEntity player) {
        if (System.currentTimeMillis() - worldReadyMs < FRAME_SETTLE_MS) return;
        if (client.currentScreen instanceof CreativeInventoryScreen) {
            METRICS.put("creativeInventoryScreenshot", screenshot(client));
        } else {
            METRICS.put("creativeInventoryScreenshot", "not-open");
        }
        client.setScreen(null);
        testCreativePick(player);
        // Low health makes the absent-heart HUD state obvious in the next captured frame.
        player.health = 8;
        METRICS.put("creativeHudCapturedHealth", player.health);
        hudReadyMs = System.currentTimeMillis();
        phase = Phase.CAPTURE_HUD;
        phaseTicks = 0;
    }

    private static void captureHud(Minecraft client, PlayerEntity player) {
        if (System.currentTimeMillis() - hudReadyMs < FRAME_SETTLE_MS / 2) return;
        METRICS.put("creativeHudScreenshot", screenshot(client));
        player.health = 20;
        phase = Phase.FIRST_JUMP_PRESS;
        phaseTicks = 0;
        flightTick = 0;
    }

    private static void testCreativePick(PlayerEntity player) {
        for (int slot = 0; slot < player.inventory.main.length; slot++) {
            ItemStack stack = player.inventory.main[slot];
            if (stack != null && stack.itemId == Block.GRAVEL.id) player.inventory.main[slot] = null;
        }
        player.inventory.selectedSlot = 0;
        boolean granted = PickBlock.pick(player, Block.GRAVEL.id, 0);
        ItemStack selected = player.getHand();
        boolean correct = granted && selected != null && selected.itemId == Block.GRAVEL.id && selected.count == 1;
        METRICS.put("creativePickGrantedOne", correct);
        if (!correct) fail("creative pick block did not grant one absent block in the selected hotbar slot");
    }

    private static void testDefaultModeCommands(Minecraft client, SmokeContext context, PlayerEntity player) {
        boolean creativeCommand = Commands.dispatch("defaultgamemode creative", context);
        boolean creativeDefault = creativeCommand && WorldDefaults.get(client.world) == GameMode.CREATIVE
            && GameModes.get(player) == GameMode.CREATIVE;
        METRICS.put("worldDefaultCreative", creativeDefault);
        if (!creativeDefault) fail("/defaultgamemode creative did not set the documented world default");
        GameModes.set(player, GameMode.SURVIVAL);
        GameModes.applyDefault(player);
        boolean appliedToNewPlayer = GameModes.get(player) == GameMode.CREATIVE && creativeFlags(player);
        METRICS.put("worldDefaultAppliedCreative", appliedToNewPlayer);
        if (!appliedToNewPlayer) fail("a player applying the creative world default did not receive creative abilities");
        boolean survivalCommand = Commands.dispatch("defaultgamemode survival", context);
        boolean survivalDefault = survivalCommand && WorldDefaults.get(client.world) == GameMode.SURVIVAL
            && GameModes.get(player) == GameMode.CREATIVE;
        METRICS.put("worldDefaultRestoredSurvival", survivalDefault);
        if (!survivalDefault) fail("/defaultgamemode survival did not restore the world default without changing the current player");
    }

    /** Drives the real jump and sneak bindings, as a key press would; the input fields refresh from them. */
    private static void press(ClientPlayerEntity player, boolean jump, boolean sneak) {
        player.updateKey(smokeClient.options.jumpKey.code, jump);
        player.updateKey(smokeClient.options.sneakKey.code, sneak);
    }

    private static void firstJumpPress(ClientPlayerEntity player) {
        press(player, true, false);
        flightFirstPressTick = flightTick;
        METRICS.put("firstJumpWasGrounded", player.onGround);
        if (!player.onGround) fail("the first flight-toggle jump was not pressed on the ground");
        phase = Phase.FIRST_JUMP_RELEASE;
        phaseTicks = 0;
    }

    private static void firstJumpRelease(Minecraft client, ClientPlayerEntity player) {
        press(player, false, false);
        if (!player.onGround) {
            phase = Phase.SECOND_JUMP_PRESS;
            phaseTicks = 0;
            return;
        }
        if (++phaseTicks > 3) {
            fail("the first jump did not lift the player into the air");
            finish(client);
        }
    }

    private static void secondJumpPress(Minecraft client, ClientPlayerEntity player) {
        if (player.onGround) {
            fail("the second flight-toggle jump was not pressed in the air");
            finishAfterFlightFailure(player);
            finish(client);
            return;
        }
        press(player, true, false);
        flightSecondPressTick = flightTick;
        METRICS.put("secondJumpWasAirborne", true);
        METRICS.put("flightTogglePressWindow", flightSecondPressTick - flightFirstPressTick);
        if (flightSecondPressTick - flightFirstPressTick > CreativeRules.FLIGHT_TOGGLE_WINDOW) {
            fail("the second jump was outside the seven-tick flight window");
        }
        phase = Phase.WAIT_FOR_FLIGHT;
        phaseTicks = 0;
    }

    private static void waitForFlight(Minecraft client, ClientPlayerEntity player) {
        press(player, false, false);
        if (Abilities.get(player).flying()) {
            METRICS.put("doubleJumpStartedFlight", true);
            phase = Phase.ASCEND;
            phaseTicks = 0;
            flightStartY = player.y;
            press(player, true, false);
            return;
        }
        if (++phaseTicks > 10) {
            fail("a second jump in the seven-tick window did not start flight");
            finish(client);
        }
    }

    private static void ascend(ClientPlayerEntity player) {
        press(player, true, false);
        if (++phaseTicks < 6) return;
        press(player, false, false);
        double raised = player.y - flightStartY;
        METRICS.put("flightJumpRise", raised);
        if (raised <= 0.1) fail("holding jump did not raise the flying player");
        player.velocityX = 0.0;
        player.velocityY = 0.0;
        player.velocityZ = 0.0;
        player.setPositionAndAngles(baseX + 0.5, floorY + 1 + player.standingEyeHeight + 0.3,
            baseZ + 0.5, 0.0F, 0.0F);
        press(player, false, true);
        descentStartY = player.y;
        phase = Phase.DESCEND;
        phaseTicks = 0;
    }

    private static void descend(ClientPlayerEntity player) {
        press(player, false, true);
        double descended = descentStartY - player.y;
        if (descended > 0.1) METRICS.put("flightSneakLoweredPlayer", true);
        if (player.onGround && !Abilities.get(player).flying()) {
            boolean lowered = descended > 0.1;
            METRICS.put("flightSneakLoweredPlayer", lowered);
            METRICS.put("landingEndedFlight", true);
            if (!lowered) fail("sneaking did not lower the player before landing");
            phase = Phase.WAIT_FOR_LANDING;
            phaseTicks = 0;
            return;
        }
        if (++phaseTicks > 40) {
            METRICS.put("flightSneakLoweredPlayer", descended > 0.1);
            fail("sneaking did not lower and land the flying player");
            phase = Phase.WAIT_FOR_LANDING;
            phaseTicks = 0;
        }
    }

    private static void waitForLanding(Minecraft client, ClientPlayerEntity player) {
        press(player, false, false);
        if (!player.onGround) {
            if (++phaseTicks > 10) {
                fail("player did not settle after the flight landing");
                finish(client);
            }
            return;
        }
        runSurvivalChecks(client, player);
        finish(client);
    }

    private static void runSurvivalChecks(Minecraft client, PlayerEntity player) {
        SmokeContext context = new SmokeContext(player, client.world);
        boolean switched = Commands.dispatch("gamemode survival", context);
        Abilities abilities = Abilities.get(player);
        boolean survivalFlags = switched && abilities.gameMode() == GameMode.SURVIVAL && !abilities.mayFly()
            && !abilities.flying() && !abilities.instabuild() && !abilities.invulnerable() && abilities.mayBuild();
        METRICS.put("survivalCommandClearedCreativeAbilities", survivalFlags);
        if (!survivalFlags) fail("/gamemode survival did not clear the creative ability flags");

        float survivalReach = client.interactionManager.getReachDistance();
        METRICS.put("survivalClientReach", survivalReach);
        if (!close(survivalReach, 4.0F)) fail("survival client reach was " + survivalReach + ", expected 4.0");

        player.health = 20;
        boolean survivalDamage = player.damage(null, 4);
        boolean damageRestored = survivalDamage && player.health < 20.0F;
        METRICS.put("survivalDamageReturnedTrue", survivalDamage);
        METRICS.put("survivalHealthAfterDamage", player.health);
        if (!damageRestored) fail("survival damage remained blocked after leaving creative");

        int existingSlot = 5;
        for (int slot = 0; slot < player.inventory.main.length; slot++) {
            ItemStack stack = player.inventory.main[slot];
            if (stack != null && stack.itemId == Block.DIRT.id) player.inventory.main[slot] = null;
        }
        player.inventory.main[existingSlot] = new ItemStack(Block.DIRT.id, 2, 0);
        player.inventory.selectedSlot = 0;
        boolean pickSucceeded = PickBlock.pick(player, Block.DIRT.id, 0);
        ItemStack selectedStack = player.getHand();
        boolean selectedExisting = pickSucceeded && player.inventory.selectedSlot == existingSlot
            && selectedStack != null && selectedStack.count == 2;
        METRICS.put("survivalPickSelectedExisting", selectedExisting);
        if (!selectedExisting) fail("survival pick block did not select the existing hotbar stack");

        testSurvivalTimedBreak(client, player);
    }

    private static void testSurvivalTimedBreak(Minecraft client, PlayerEntity player) {
        int x = baseX + 2;
        int y = floorY + 1;
        int z = baseZ + 4;
        client.world.setBlock(x, y, z, Block.STONE.id);
        player.inventory.main[player.inventory.selectedSlot] = null;
        SingleplayerInteractionManager manager = (SingleplayerInteractionManager) client.interactionManager;
        manager.cancelBlockBreaking();
        manager.attackBlock(x, y, z, 1);
        manager.processBlockBreakingAction(x, y, z, 1);
        manager.processBlockBreakingAction(x, y, z, 1);
        manager.update(1.0F);
        float oneTickProgress = client.inGameHud.progress;
        boolean remains = client.world.getBlockId(x, y, z) == Block.STONE.id;
        boolean timed = remains && oneTickProgress >= 0.0F && oneTickProgress < 1.0F;
        METRICS.put("survivalBlockRemainsAfterOneTick", remains);
        METRICS.put("survivalBlockProgressAfterOneTick", oneTickProgress);
        if (!timed) fail("survival broke hard stone immediately or reached progress 1 in one tick");
    }

    private static void finishAfterFlightFailure(ClientPlayerEntity player) {
        press(player, false, false);
    }

    private static String screenshot(Minecraft client) {
        return Screenshot.take(Minecraft.getRunDirectory(), client.displayWidth, client.displayHeight);
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) < TOLERANCE;
    }

    private static void fail(String reason) {
        FAILURES.add(reason);
    }

    private static void finish(Minecraft client) {
        if (finished) return;
        finished = true;
        phase = Phase.DONE;
        if (client.player != null) {
            client.player.releaseAllKeys();
        }
        if (client.world != null) WorldDefaults.set(client.world, GameMode.SURVIVAL);
        client.options.difficulty = oldDifficulty;
        if (client.world != null) client.world.difficulty = oldDifficulty;
        boolean passed = FAILURES.isEmpty();
        if (passed) {
            SmokeChecks.LOGGER.info("LARPCRAFT-CREATIVE-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-CREATIVE-SMOKE: FAIL {} metrics={}", FAILURES, METRICS);
        }
        if (Features.isEnabled("larpcraft-blocks")) {
            // The content scenario runs last; its verdict carries this run's exit status.
            BlocksGameplaySmoke.start(client, !passed);
            return;
        }
        System.exit(passed ? 0 : 1);
    }

    private static final class SmokeContext implements Commands.Context {
        private final PlayerEntity player;
        private final World world;
        private final List<String> messages = new ArrayList<>();

        private SmokeContext(PlayerEntity player, World world) {
            this.player = player;
            this.world = world;
        }

        @Override
        public PlayerEntity self() {
            return player;
        }

        @Override
        public World world() {
            return world;
        }

        @Override
        public PlayerEntity player(String name) {
            return name != null && name.equalsIgnoreCase(player.name) ? player : null;
        }

        @Override
        public void send(String message) {
            messages.add(message);
        }
    }
}
