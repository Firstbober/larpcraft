package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.food.FoodFeature;
import com.firstbober.larpcraft.food.MelonStem;
import com.firstbober.larpcraft.food.MelonStemBlock;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.FurnaceScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Dedicated-server companion of the food loopback: the client plants the seeds; the server grows the stem
 * through metadata 3 and 7 that the client reads back; the client digs one melon and the server counts the
 * slices; the client opens a furnace and watches the server cook raw beef into steak; zombies and chickens
 * die and their drops reach the client.
 */
@Environment(EnvType.SERVER)
public final class FOODMultiplayerServerSmoke {
    /** Longer than the client's 120 s, which start about a minute later: the client must report its reason first. */
    private static final long TIMEOUT_MS = 240_000L;
    private static final int RUNWAY_Y = 100;
    private static final int MIN_KILLS = 6;
    private static final int MAX_KILLS = 20;
    private static final int HOLD_TICKS = 30;
    private static final int GROW_TICK_LIMIT = 5000;
    private enum Phase {
        JOIN, PLANT, META_0, META_3, META_7, MELON, FURNACE_OPEN, FURNACE_COOK, FURNACE_HOLD, FURNACE_CLOSE,
        ZOMBIES, ZOMBIE_HOLD, CHICKENS, CHICKEN_HOLD, DISCONNECT, DONE
    }
    /** Server ticks each metadata value is held, so the client reads every age before the next one. */
    private static final int AGE_0_TICKS = 5;
    private static final int AGE_TICKS = 10;
    private static final List<Integer> STEM_AGES = new ArrayList<>();
    private static final List<Integer> ZOMBIE_COUNTS = new ArrayList<>();
    private static final List<Integer> CHICKEN_COUNTS = new ArrayList<>();
    private static final Random RANDOM = new Random(20261221L);

    private static Phase phase = Phase.JOIN;
    private static long deadline;
    private static int baseX;
    private static int baseZ;
    private static int phaseTicks;
    private static int kills;
    private static int held;
    private static int cookTicks;
    private static int slices;
    private static int melonItems;
    private static int zombieFeathers;
    private static int chickenFlesh;
    private static boolean positioned;
    private static Block melon;
    private static FurnaceBlockEntity furnace;

    private FOODMultiplayerServerSmoke() {
    }

    public static boolean serverDone() {
        return phase == Phase.DONE;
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
            if (player == null) pass(server);
            return;
        }
        if (player == null) {
            if (phase != Phase.JOIN) fail("client disconnected in " + phase);
            return;
        }
        if (phase == Phase.JOIN) {
            prepare(player);
            next(Phase.PLANT);
            return;
        }
        World world = player.world;
        int limit = phase == Phase.MELON ? 1200 : 400;
        if (++phaseTicks > limit) {
            fail("timed out in " + phase + " at " + coords());
            return;
        }
        switch (phase) {
            case PLANT -> {
                if (!isStem(world, 0)) return;
                STEM_AGES.add(0);
                next(Phase.META_0);
            }
            case META_0 -> {
                if (phaseTicks < AGE_0_TICKS) return;
                grow(world, 3);
                next(Phase.META_3);
            }
            case META_3 -> {
                if (phaseTicks < AGE_TICKS) return;
                grow(world, MelonStem.MAX_AGE);
                // A stick in the hand: the rest of the scenario interacts with an ordinary item.
                player.inventory.main[0] = new ItemStack(Item.STICK, 1);
                next(Phase.META_7);
            }
            case META_7 -> {
                if (phaseTicks < AGE_TICKS) return;
                if (melon != null) world.setBlock(baseX + 2, RUNWAY_Y, baseZ + 2, melon.id, 0);
                next(melon != null ? Phase.MELON : Phase.FURNACE_OPEN);
            }
            case MELON -> {
                if (!world.isAir(baseX + 2, RUNWAY_Y, baseZ + 2)) return;
                slices = count(world, FoodFeature.melonSlice.id, baseX + 2, baseZ + 2);
                melonItems = count(world, melon.asItem().id, baseX + 2, baseZ + 2);
                if (slices < 3 || slices > 7 || melonItems != 0) {
                    fail("the melon at " + (baseX + 2) + ",100," + (baseZ + 2) + " dropped " + slices + " slices and " + melonItems + " blocks");
                    return;
                }
                next(Phase.FURNACE_OPEN);
            }
            case FURNACE_OPEN -> {
                if (furnace == null) {
                    world.setBlock(baseX + 4, RUNWAY_Y, baseZ + 2, Block.FURNACE.id, 2);
                    furnace = (FurnaceBlockEntity) world.getBlockEntity(baseX + 4, RUNWAY_Y, baseZ + 2);
                    furnace.setStack(0, new ItemStack(FoodFeature.rawBeef, 1));
                    furnace.setStack(1, new ItemStack(Item.COAL, 1));
                }
                if (player.currentScreenHandler instanceof FurnaceScreenHandler) next(Phase.FURNACE_COOK);
            }
            case FURNACE_COOK -> {
                // Ten ticks for the client to receive the window with the raw beef, then the furnace's own
                // cook at twenty ticks per server tick.
                if (phaseTicks < 10) return;
                for (int i = 0; i < 20 && furnace.getStack(2) == null; i++) {
                    furnace.tick();
                    cookTicks++;
                }
                ItemStack output = furnace.getStack(2);
                if (output != null) {
                    if (output.itemId != FoodFeature.cookedBeef.id || output.count != 1 || furnace.getStack(0) != null) {
                        fail("the furnace at " + (baseX + 4) + ",100," + (baseZ + 2) + " cooked " + output.itemId + " x" + output.count);
                        return;
                    }
                    next(Phase.FURNACE_HOLD);
                }
            }
            case FURNACE_HOLD -> {
                if (phaseTicks >= 20) next(Phase.FURNACE_CLOSE);
            }
            case FURNACE_CLOSE -> {
                if (!(player.currentScreenHandler instanceof FurnaceScreenHandler) || phaseTicks >= 100) {
                    world.setBlock(baseX + 4, RUNWAY_Y, baseZ + 2, 0);
                    next(Phase.ZOMBIES);
                }
            }
            case ZOMBIES -> {
                int[] drops = kill(world, new ZombieEntity(world), baseX, baseZ + 3, FoodFeature.rottenFlesh.id, Item.FEATHER.id);
                ZOMBIE_COUNTS.add(drops[0]);
                zombieFeathers += drops[1];
                kills++;
                held += drops[0];
                if ((kills >= MIN_KILLS && held > 0) || kills >= MAX_KILLS) next(Phase.ZOMBIE_HOLD);
            }
            case ZOMBIE_HOLD -> {
                if (phaseTicks < HOLD_TICKS) return;
                clearDrops(world, baseX, baseZ + 3);
                kills = 0;
                held = 0;
                next(Phase.CHICKENS);
            }
            case CHICKENS -> {
                int[] drops = kill(world, new ChickenEntity(world), baseX + 3, baseZ + 3, Item.FEATHER.id, FoodFeature.rottenFlesh.id);
                CHICKEN_COUNTS.add(drops[0]);
                chickenFlesh += drops[1];
                kills++;
                held += drops[0];
                if ((kills >= MIN_KILLS && held > 0) || kills >= MAX_KILLS) next(Phase.CHICKEN_HOLD);
            }
            case CHICKEN_HOLD -> {
                if (phaseTicks < HOLD_TICKS) return;
                clearDrops(world, baseX + 3, baseZ + 3);
                next(Phase.DISCONNECT);
            }
            default -> { }
        }
        if (zombieFeathers != 0 || chickenFlesh != 0) {
            fail("zombies dropped " + zombieFeathers + " feathers and chickens " + chickenFlesh + " rotten flesh");
        }
    }

    private static void prepare(ServerPlayerEntity player) {
        World world = player.world;
        var site = world.getSpawnPos();
        baseX = site.x + 32;
        baseZ = site.z;
        positioned = true;
        for (int x = baseX - 3; x <= baseX + 7; x++) {
            for (int z = baseZ - 2; z <= baseZ + 5; z++) {
                world.setBlock(x, RUNWAY_Y - 1, z, Block.STONE.id, 0);
                for (int y = RUNWAY_Y; y <= RUNWAY_Y + 5; y++) world.setBlock(x, y, z, 0);
            }
        }
        // Noon: the stem grows only under raw light 9 at the block above it.
        world.setTime(6000L);
        world.setBlock(baseX, RUNWAY_Y - 1, baseZ + 2, Block.FARMLAND.id, 0);
        melon = Features.isEnabled("larpcraft-blocks")
            ? BlockRegistry.INSTANCE.get(Identifier.of("larpcraft-blocks:melon")) : null;
        for (int i = 0; i < player.inventory.main.length; i++) player.inventory.main[i] = null;
        for (int i = 0; i < player.inventory.armor.length; i++) player.inventory.armor[i] = null;
        player.inventory.selectedSlot = 0;
        player.inventory.main[0] = new ItemStack(FoodFeature.melonSeeds, 4);
        player.networkHandler.teleport(baseX + 0.5, RUNWAY_Y, baseZ + 0.5, 0.0F, 10.0F);
    }

    /** Grows the stem through its own random tick until it reaches the age, which must land. */
    private static void grow(World world, int age) {
        MelonStemBlock stem = FoodFeature.melonStem;
        int ticks = 0;
        while (world.getBlockMeta(baseX, RUNWAY_Y, baseZ + 2) < age && ticks < GROW_TICK_LIMIT) {
            stem.onTick(world, baseX, RUNWAY_Y, baseZ + 2, RANDOM);
            ticks++;
        }
        int reached = world.getBlockMeta(baseX, RUNWAY_Y, baseZ + 2);
        STEM_AGES.add(reached);
        if (reached != age) fail("the stem at " + baseX + ",100," + (baseZ + 2) + " reached age " + reached + " instead of " + age + " under light " + world.getLightLevel(baseX, RUNWAY_Y + 1, baseZ + 2));
    }

    /** Kills the mob where it stands and returns how many of the two items it dropped; they stay on the ground. */
    private static int[] kill(World world, LivingEntity mob, int x, int z, int first, int second) {
        int before = count(world, first, x, z);
        int secondBefore = count(world, second, x, z);
        mob.setPosition(x + 0.5, RUNWAY_Y, z + 0.5);
        world.spawnEntity(mob);
        mob.damage(null, 1000);
        return new int[]{count(world, first, x, z) - before, count(world, second, x, z) - secondBefore};
    }

    private static int count(World world, int itemId, int x, int z) {
        int count = 0;
        for (Object entity : world.entities) {
            if (entity instanceof ItemEntity item && !item.dead && item.stack != null && item.stack.itemId == itemId
                && Math.abs(item.x - x) <= 1.5 && Math.abs(item.z - z) <= 1.5) count++;
        }
        return count;
    }

    private static void clearDrops(World world, int x, int z) {
        for (Object entity : world.entities) {
            if (entity instanceof ItemEntity item && Math.abs(item.x - x) <= 2.0 && Math.abs(item.z - z) <= 2.0) item.dead = true;
        }
    }

    private static boolean isStem(World world, int age) {
        return world.getBlockId(baseX, RUNWAY_Y, baseZ + 2) == FoodFeature.melonStem.id
            && world.getBlockMeta(baseX, RUNWAY_Y, baseZ + 2) == age;
    }

    private static String coords() {
        return positioned ? "stem=" + baseX + ",100," + (baseZ + 2) + " melon=" + (baseX + 2) + ",100," + (baseZ + 2)
            + " furnace=" + (baseX + 4) + ",100," + (baseZ + 2) + " zombie=" + baseX + ",100," + (baseZ + 3)
            + " chicken=" + (baseX + 3) + ",100," + (baseZ + 3) : "unassigned";
    }

    private static void next(Phase value) {
        phase = value;
        phaseTicks = 0;
    }

    private static void pass(MinecraftServer server) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.info("LARPCRAFT-FOOD-MULTIPLAYER: SERVER OK {coordinates={},stemAges={},melonChecked={},melonSlices={},melonBlocks={},furnaceCookTicks={},zombieFlesh={},zombieFeathers={},chickenFeathers={},chickenFlesh={}}",
            coords(), STEM_AGES, melon != null, slices, melonItems, cookTicks, ZOMBIE_COUNTS, zombieFeathers, CHICKEN_COUNTS, chickenFlesh);
        server.stop();
    }

    private static void fail(String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-FOOD-MULTIPLAYER: SERVER FAIL {reason={},coordinates={}}", reason, coords());
        Runtime.getRuntime().halt(1);
    }
}
