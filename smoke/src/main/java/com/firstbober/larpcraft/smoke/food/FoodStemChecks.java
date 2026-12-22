package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.food.FoodFeature;
import com.firstbober.larpcraft.food.MelonStem;
import com.firstbober.larpcraft.food.MelonStemBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The melon stem in a local world: seeds, growth, fruiting, seed drops and the stems that cannot grow. */
final class FoodStemChecks {
    /** The row every stem stands on; the player is at {@code baseZ + 0.5}, the runway wall at {@code baseZ + 16}. */
    private static final int ROW_OFFSET = 4;
    private static final int GROWTH_TICK_LIMIT = 20_000;
    private static final int FRUIT_TICK_LIMIT = 20_000;
    private static final int NO_FRUIT_TICKS = 3000;
    private static final int DARKNESS_TICK_LIMIT = 100;
    /** {@link MelonStem#DX}/{@link MelonStem#DZ} index of the east cell, the one the site leaves over stone. */
    private static final int EAST = 1;

    private FoodStemChecks() {
    }

    static int rowZ(int baseZ) {
        return baseZ + ROW_OFFSET;
    }

    static int[] pickBlockStem(int baseX, int baseZ, int floorY) {
        return new int[]{baseX + 11, floorY + 1, rowZ(baseZ)};
    }

    static void clearStem(World world, int[] stem) {
        world.setBlock(stem[0], stem[1], stem[2], 0);
    }

    /**
     * Four columns on the runway row: a stem whose neighbours are air over farmland (north), dirt (south),
     * a grass block (west) and stone (east); one whose neighbours are all blocked; one inside a sealed dark
     * box; and columns for the drop and pick-block checks.
     */
    static void buildSite(World world, int baseX, int baseZ, int floorY) {
        int z = rowZ(baseZ);
        int y = floorY + 1;
        MelonStemBlock stem = FoodFeature.melonStem;
        world.setBlock(baseX, floorY, z, Block.FARMLAND.id, 0);
        world.setBlock(baseX, floorY, z - 1, Block.FARMLAND.id, 0);
        world.setBlock(baseX, floorY, z + 1, Block.DIRT.id, 0);
        world.setBlock(baseX - 1, floorY, z, Block.GRASS_BLOCK.id, 0);
        for (int[] cell : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
            world.setBlock(baseX + cell[0], y, z + cell[1], 0);
        }

        world.setBlock(baseX + 4, floorY, z, Block.FARMLAND.id, 0);
        for (int[] cell : new int[][]{{0, -1}, {0, 1}, {-1, 0}}) {
            world.setBlock(baseX + 4 + cell[0], y, z + cell[1], Block.STONE.id);
        }

        world.setBlock(baseX + 8, floorY, z, Block.FARMLAND.id, 0);
        world.setBlock(baseX + 8, y + 1, z, Block.STONE.id);
        for (int[] cell : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
            world.setBlock(baseX + 8 + cell[0], y, z + cell[1], Block.STONE.id);
        }
        // The box is sealed before the stem goes in; its light settles over the next ticks.
        world.setBlock(baseX + 8, y, z, 0);
        world.setBlock(baseX + 8, y, z, stem.id, 5);

        world.setBlock(baseX - 8, floorY, z, Block.FARMLAND.id, 0);
        world.setBlock(baseX + 11, floorY, z, Block.FARMLAND.id, 0);
        // The column without farmland keeps the runway's stone floor.
        world.setBlock(baseX - 4, floorY, z, Block.STONE.id, 0);
    }

    /** Seeds plant on the top face of farmland into air and consume one; every other use changes nothing. */
    static boolean seeds(PlayerEntity player, World world, int baseX, int baseZ, int floorY) {
        int y = floorY + 1;
        int z = rowZ(baseZ);
        MelonStemBlock stem = FoodFeature.melonStem;
        ItemStack seeds = new ItemStack(FoodFeature.melonSeeds, 3);
        boolean planted = seeds.useOnBlock(player, world, baseX, floorY, z, 1)
            && isStem(world, baseX, y, z, 0) && seeds.count == 2;
        world.setBlock(baseX, y, z, 0);
        boolean sidesRefused = !seeds.useOnBlock(player, world, baseX, floorY, z, 0)
            && !seeds.useOnBlock(player, world, baseX, floorY, z, 4)
            && world.isAir(baseX, y, z) && seeds.count == 2;
        world.setBlock(baseX, y, z, Block.STONE.id);
        boolean occupiedRefused = !seeds.useOnBlock(player, world, baseX, floorY, z, 1)
            && world.getBlockId(baseX, y, z) == Block.STONE.id && seeds.count == 2;
        world.setBlock(baseX, y, z, 0);
        boolean stoneRefused = !seeds.useOnBlock(player, world, baseX - 4, floorY, z, 1)
            && world.isAir(baseX - 4, y, z) && seeds.count == 2;
        boolean passed = planted && sidesRefused && occupiedRefused && stoneRefused;
        FOODGameplaySmoke.metric("seedsPlanted", planted);
        FOODGameplaySmoke.metric("seedsRefusedElsewhere", sidesRefused && occupiedRefused && stoneRefused);
        FOODGameplaySmoke.metric("seedsLeft", seeds.count);
        if (!passed) {
            FOODGameplaySmoke.fail("seeds did not plant only on the top face of farmland into air at x=" + baseX
                + " y=" + floorY + " z=" + z + ": planted=" + planted + " sides=" + sidesRefused
                + " occupied=" + occupiedRefused + " stone=" + stoneRefused);
        }
        return true;
    }

    /** Under light 9 or more a stem advances 0 → 7 through 26.4.1's growth roll. */
    static boolean grow(World world, int baseX, int baseZ, int floorY) {
        int y = floorY + 1;
        int z = rowZ(baseZ);
        MelonStemBlock stem = FoodFeature.melonStem;
        world.setBlock(baseX, floorY, z, Block.FARMLAND.id, 0);
        world.setBlock(baseX, y, z, stem.id, 0);
        int light = world.getLightLevel(baseX, y + 1, z);
        Random random = new Random(7L);
        int ticks = 0;
        while (world.getBlockMeta(baseX, y, z) < MelonStem.MAX_AGE && ticks < GROWTH_TICK_LIMIT) {
            stem.onTick(world, baseX, y, z, random);
            ticks++;
        }
        int age = world.getBlockMeta(baseX, y, z);
        boolean passed = light >= 9 && isStem(world, baseX, y, z, MelonStem.MAX_AGE);
        FOODGameplaySmoke.metric("stemLight", light);
        FOODGameplaySmoke.metric("stemAge", age);
        FOODGameplaySmoke.metric("growthTicks", ticks);
        if (!passed) {
            FOODGameplaySmoke.fail("the stem at x=" + baseX + " y=" + y + " z=" + z + " did not reach age 7 under light "
                + light + " after " + ticks + " ticks: age=" + age);
        }
        return true;
    }

    /**
     * With the melon: a stem at age 7 fruits exactly once into an air cell over farmland, dirt or a grass
     * block, stops, fruits again once its melon is gone, and stays at 7 beside a melon it did not place when
     * no cell is free. Without the melon: it stays 7 and fruits never.
     */
    static boolean fruit(World world, int baseX, int baseZ, int floorY, Block melon) {
        int y = floorY + 1;
        int z = rowZ(baseZ);
        MelonStemBlock stem = FoodFeature.melonStem;
        Random random = new Random(11L);
        int x = baseX;
        if (melon == null) {
            drive(world, stem, x, y, z, random, NO_FRUIT_TICKS);
            int age = world.getBlockMeta(x, y, z);
            boolean free = allAir(world, x, y, z);
            boolean passed = age == MelonStem.MAX_AGE && free;
            FOODGameplaySmoke.metric("stemWithoutMelonAge", age);
            FOODGameplaySmoke.metric("stemWithoutMelonStays7", passed);
            if (!passed) FOODGameplaySmoke.fail("without larpcraft-blocks the stem at x=" + x + " y=" + y + " z=" + z + " changed: age=" + age + " neighboursFree=" + free);
            return true;
        }

        int ticks = 0;
        while (world.getBlockMeta(x, y, z) == MelonStem.MAX_AGE && ticks < FRUIT_TICK_LIMIT) {
            stem.onTick(world, x, y, z, random);
            ticks++;
        }
        int[] firstFruit = findMelon(world, x, y, z, melon);
        // Exactly one melon, and never over the stone column: only air over farmland, dirt or a grass block takes it.
        boolean firstOk = isStem(world, x, y, z, MelonStem.ATTACHED) && firstFruit[1] >= 0 && firstFruit[1] != EAST
            && melons(world, x, y, z, melon) == 1;
        for (int i = 0; i < NO_FRUIT_TICKS; i++) stem.onTick(world, x, y, z, random);
        boolean stopped = isStem(world, x, y, z, MelonStem.ATTACHED) && melons(world, x, y, z, melon) == 1;
        world.setBlock(firstFruit[0], y, firstFruit[2], 0);
        boolean reverted = isStem(world, x, y, z, MelonStem.MAX_AGE);
        int secondTicks = 0;
        while (world.getBlockMeta(x, y, z) == MelonStem.MAX_AGE && secondTicks < FRUIT_TICK_LIMIT) {
            stem.onTick(world, x, y, z, random);
            secondTicks++;
        }
        int[] secondFruit = findMelon(world, x, y, z, melon);
        boolean secondOk = isStem(world, x, y, z, MelonStem.ATTACHED) && secondFruit[1] >= 0 && secondFruit[1] != EAST
            && melons(world, x, y, z, melon) == 1;

        int bx = baseX + 4;
        world.setBlock(bx + 1, y, z, melon.id, 0);
        world.setBlock(bx, y, z, stem.id, MelonStem.MAX_AGE);
        for (int i = 0; i < NO_FRUIT_TICKS; i++) stem.onTick(world, bx, y, z, random);
        boolean blocked = isStem(world, bx, y, z, MelonStem.MAX_AGE) && melons(world, bx, y, z, melon) == 1
            && world.getBlockId(bx + 1, y, z) == melon.id;
        boolean passed = firstOk && stopped && reverted && secondOk && blocked;
        FOODGameplaySmoke.metric("fruitTicks", ticks);
        FOODGameplaySmoke.metric("secondFruitTicks", secondTicks);
        FOODGameplaySmoke.metric("firstFruitCell", firstFruit[0] + "," + firstFruit[2]);
        FOODGameplaySmoke.metric("fruitStops", stopped);
        FOODGameplaySmoke.metric("fruitRevertsAndRefruits", reverted && secondOk);
        FOODGameplaySmoke.metric("stemBesidePlacedMelonStays7", blocked);
        if (!passed) {
            FOODGameplaySmoke.fail("the stem at x=" + x + " y=" + y + " z=" + z + " did not fruit once into a valid cell and stop: first="
                + firstOk + " stopped=" + stopped + " reverted=" + reverted + " second=" + secondOk + " blocked=" + blocked);
        }
        // Leave the first stem fruiting for the screenshot, and clear the blocked one.
        for (int[] cell : new int[][]{{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) world.setBlock(bx + cell[0], y, z + cell[1], 0);
        return true;
    }

    /** A broken stem drops 0..3 seeds at every age, the fruited one included. */
    static boolean drops(World world, int baseX, int baseZ, int floorY) {
        int y = floorY + 1;
        int z = rowZ(baseZ);
        MelonStemBlock stem = FoodFeature.melonStem;
        int x = baseX - 8;
        int seeds = FoodFeature.melonSeeds.id;
        List<Integer> counts = new ArrayList<>();
        for (int age = 0; age <= MelonStem.ATTACHED; age++) {
            world.setBlock(x, y, z, stem.id, age);
            FOODGameplaySmoke.clearDrops(world, x, y, z);
            stem.dropStacks(world, x, y, z, age);
            counts.add(FOODGameplaySmoke.countDrops(world, seeds, x, y, z));
            world.setBlock(x, y, z, 0);
        }
        boolean passed = counts.stream().allMatch(count -> count >= 0 && count <= 3);
        FOODGameplaySmoke.metric("seedDropsByAge", counts);
        FOODGameplaySmoke.metric("seedDrops", passed);
        if (!passed) FOODGameplaySmoke.fail("a stem at x=" + x + " y=" + y + " z=" + z + " dropped out of 0..3 seeds: " + counts);
        return true;
    }

    static void breakStems(World world, int baseX, int baseZ, int floorY) {
        int y = floorY + 1;
        int z = rowZ(baseZ);
        world.setBlock(baseX - 4, y, z, FoodFeature.melonStem.id, 3);
    }

    /** A stem without farmland breaks on its next tick; a sealed one breaks once the light has settled below 8. */
    static boolean breaks(World world, int baseX, int baseZ, int floorY, int tick) {
        int y = floorY + 1;
        int z = rowZ(baseZ);
        int bareX = baseX - 4;
        int darkX = baseX + 8;
        int seeds = FoodFeature.melonSeeds.id;
        MelonStemBlock stem = FoodFeature.melonStem;
        stem.onTick(world, bareX, y, z, new Random(13L));
        boolean bareBroken = world.isAir(bareX, y, z);
        int bareDrops = FOODGameplaySmoke.countDrops(world, seeds, bareX, y, z);
        int brightness = world.getBrightness(darkX, y, z);
        boolean skyLight = world.hasSkyLight(darkX, y, z);
        if (brightness >= 8 || skyLight) {
            if (tick < DARKNESS_TICK_LIMIT) return false;
            FOODGameplaySmoke.fail("the sealed box at x=" + darkX + " y=" + y + " z=" + z + " did not go dark: brightness="
                + brightness + " skyLight=" + skyLight);
            return true;
        }
        if (!world.isAir(darkX, y, z)) stem.onTick(world, darkX, y, z, new Random(17L));
        boolean darkBroken = world.isAir(darkX, y, z);
        int darkDrops = FOODGameplaySmoke.countDrops(world, seeds, darkX, y, z);
        boolean passed = bareBroken && bareDrops >= 0 && bareDrops <= 3 && darkBroken && darkDrops >= 0 && darkDrops <= 3;
        FOODGameplaySmoke.metric("stemWithoutFarmlandBroken", bareBroken);
        FOODGameplaySmoke.metric("stemWithoutFarmlandDrops", bareDrops);
        FOODGameplaySmoke.metric("darkStemBrightness", brightness);
        FOODGameplaySmoke.metric("stemInDarkBroken", darkBroken);
        FOODGameplaySmoke.metric("stemInDarkDrops", darkDrops);
        FOODGameplaySmoke.metric("stemsBreak", passed);
        if (!passed) {
            FOODGameplaySmoke.fail("a stem that cannot grow did not break and drop 0..3 seeds at x=" + bareX + "/" + darkX
                + " y=" + y + " z=" + z + ": bare=" + bareBroken + "/" + bareDrops + " dark=" + darkBroken + "/" + darkDrops);
        }
        return true;
    }

    static void placePickBlockStem(World world, int baseX, int baseZ, int floorY) {
        int[] stem = pickBlockStem(baseX, baseZ, floorY);
        world.setBlock(stem[0], stem[1], stem[2], FoodFeature.melonStem.id, 2);
    }

    private static int drive(World world, MelonStemBlock stem, int x, int y, int z, Random random, int ticks) {
        for (int i = 0; i < ticks; i++) stem.onTick(world, x, y, z, random);
        return ticks;
    }

    private static boolean isStem(World world, int x, int y, int z, int age) {
        return world.getBlockId(x, y, z) == FoodFeature.melonStem.id && world.getBlockMeta(x, y, z) == age;
    }

    private static boolean allAir(World world, int x, int y, int z) {
        for (int i = 0; i < MelonStem.DX.length; i++) {
            if (!world.isAir(x + MelonStem.DX[i], y, z + MelonStem.DZ[i])) return false;
        }
        return true;
    }

    private static int melons(World world, int x, int y, int z, Block melon) {
        int count = 0;
        for (int i = 0; i < MelonStem.DX.length; i++) {
            if (world.getBlockId(x + MelonStem.DX[i], y, z + MelonStem.DZ[i]) == melon.id) count++;
        }
        return count;
    }

    /** The first melon beside a position as {@code {x, cell index in DX/DZ, z}}, or {@code {x, -1, z}} when there is none. */
    private static int[] findMelon(World world, int x, int y, int z, Block melon) {
        for (int i = 0; i < MelonStem.DX.length; i++) {
            if (world.getBlockId(x + MelonStem.DX[i], y, z + MelonStem.DZ[i]) == melon.id) {
                return new int[]{x + MelonStem.DX[i], i, z + MelonStem.DZ[i]};
            }
        }
        return new int[]{x, -1, z};
    }
}
