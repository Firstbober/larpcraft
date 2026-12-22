package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.food.FoodFeature;
import net.minecraft.block.Block;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipeManager;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.world.World;

/** The furnace recipes, the melon's slice drop and the two crafting recipes, in a local world. */
final class FoodCookingChecks {
    private static final int COOK_TICKS = 200;
    private static final int TICK_LIMIT = 1200;
    /** Loot table {@code blocks/melon}: a uniform count between these two. */
    private static final int MELON_SLICES_MIN = 3;
    private static final int MELON_SLICES_MAX = 7;

    private static int chickenTicks;
    private static int stackedTicks;
    private static int beefTicks;
    private static int stoneTicks;
    private static boolean chickenOk;
    private static boolean stackedOk;
    private static boolean beefOk;
    private static boolean stoneOk;
    private static int slices;
    private static int melonItems;
    private static int melonX;
    private static int melonY;
    private static int melonZ;

    private FoodCookingChecks() {
    }

    /** A real furnace cooks raw chicken to cooked chicken twice, raw beef to steak, and cobblestone to stone. */
    static void smelt(World world, int baseX, int baseZ, int floorY) {
        int x = baseX - 6;
        int y = floorY + 1;
        int z = FoodStemChecks.rowZ(baseZ);
        world.setBlock(x, y, z, Block.FURNACE.id, 0);
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) world.getBlockEntity(x, y, z);
        furnace.setStack(0, new ItemStack(FoodFeature.rawChicken, 2));
        furnace.setStack(1, new ItemStack(Item.COAL, 1));
        int ticks = 0;
        while (furnace.getStack(2) == null && ticks < TICK_LIMIT) {
            furnace.tick();
            ticks++;
        }
        chickenTicks = ticks;
        ItemStack output = furnace.getStack(2);
        chickenOk = output != null && output.itemId == FoodFeature.cookedChicken.id && output.count == 1
            && furnace.getStack(0) != null && furnace.getStack(0).count == 1;
        while ((furnace.getStack(2) == null || furnace.getStack(2).count < 2) && ticks < TICK_LIMIT) {
            furnace.tick();
            ticks++;
        }
        stackedTicks = ticks - chickenTicks;
        output = furnace.getStack(2);
        stackedOk = output != null && output.itemId == FoodFeature.cookedChicken.id && output.count == 2 && furnace.getStack(0) == null;

        furnace.setStack(0, new ItemStack(FoodFeature.rawBeef, 1));
        furnace.setStack(2, null);
        int start = ticks;
        while (furnace.getStack(2) == null && ticks < TICK_LIMIT) {
            furnace.tick();
            ticks++;
        }
        beefTicks = ticks - start;
        output = furnace.getStack(2);
        beefOk = output != null && output.itemId == FoodFeature.cookedBeef.id && output.count == 1 && furnace.getStack(0) == null;

        furnace.setStack(0, new ItemStack(Block.COBBLESTONE, 1));
        furnace.setStack(2, null);
        start = ticks;
        while (furnace.getStack(2) == null && ticks < TICK_LIMIT) {
            furnace.tick();
            ticks++;
        }
        stoneTicks = ticks - start;
        output = furnace.getStack(2);
        stoneOk = output != null && output.itemId == Block.STONE.id && output.count == 1 && furnace.getStack(0) == null;
        world.setBlock(x, y, z, 0);
    }

    static boolean verifySmelting() {
        boolean passed = chickenOk && chickenTicks == COOK_TICKS && stackedOk && stackedTicks == COOK_TICKS
            && beefOk && beefTicks == COOK_TICKS && stoneOk && stoneTicks == COOK_TICKS;
        FOODGameplaySmoke.metric("chickenCookTicks", chickenTicks);
        FOODGameplaySmoke.metric("chickenStacksAfterTicks", stackedTicks);
        FOODGameplaySmoke.metric("beefCookTicks", beefTicks);
        FOODGameplaySmoke.metric("cobblestoneCookTicks", stoneTicks);
        FOODGameplaySmoke.metric("smelting", passed);
        if (!passed) {
            FOODGameplaySmoke.fail("the furnace did not cook chicken, beef and cobblestone one item per 200 ticks: chicken="
                + chickenOk + "@" + chickenTicks + " stacked=" + stackedOk + "@" + stackedTicks + " beef=" + beefOk + "@"
                + beefTicks + " stone=" + stoneOk + "@" + stoneTicks);
        }
        return true;
    }

    /** Breaks a melon through the block's own {@code afterBreak} and counts what lands. */
    static void breakMelon(World world, PlayerEntity player, int baseX, int baseZ, int floorY, Block melon) {
        if (melon == null) return;
        melonX = baseX - 2;
        melonY = floorY + 1;
        melonZ = FoodStemChecks.rowZ(baseZ);
        world.setBlock(melonX, melonY, melonZ, melon.id, 0);
        FOODGameplaySmoke.clearDrops(world, melonX, melonY, melonZ);
        int slicesBefore = FOODGameplaySmoke.countDrops(world, FoodFeature.melonSlice.id, melonX, melonY, melonZ);
        int melonsBefore = FOODGameplaySmoke.countDrops(world, melon.asItem().id, melonX, melonY, melonZ);
        melon.afterBreak(world, player, melonX, melonY, melonZ, 0);
        world.setBlock(melonX, melonY, melonZ, 0);
        slices = FOODGameplaySmoke.countDrops(world, FoodFeature.melonSlice.id, melonX, melonY, melonZ) - slicesBefore;
        melonItems = FOODGameplaySmoke.countDrops(world, melon.asItem().id, melonX, melonY, melonZ) - melonsBefore;
        FOODGameplaySmoke.clearDrops(world, melonX, melonY, melonZ);
    }

    static boolean verifyMelonDrop(Block melon) {
        if (melon == null) {
            FOODGameplaySmoke.metric("melonDropChecked", false);
            return true;
        }
        boolean passed = slices >= MELON_SLICES_MIN && slices <= MELON_SLICES_MAX && melonItems == 0;
        FOODGameplaySmoke.metric("melonDropChecked", true);
        FOODGameplaySmoke.metric("melonSlices", slices);
        FOODGameplaySmoke.metric("melonBlockDrops", melonItems);
        FOODGameplaySmoke.metric("melonDrop", passed);
        if (!passed) {
            FOODGameplaySmoke.fail("breaking the melon at x=" + melonX + " y=" + melonY + " z=" + melonZ + " dropped " + slices
                + " slices and " + melonItems + " melon blocks instead of 3..7 slices and no block");
        }
        return true;
    }

    /** One slice crafts a seed; nine craft the melon when {@code larpcraft-blocks} supplies it, otherwise nothing. */
    static boolean checkRecipes(Block melon) {
        CraftingInventory grid = new CraftingInventory(new ScreenHandler() {
            @Override
            public boolean canUse(PlayerEntity player) {
                return true;
            }
        }, 3, 3);
        ItemStack slice = new ItemStack(FoodFeature.melonSlice, 1);
        ItemStack one = craft(grid, slice, 1);
        ItemStack nine = craft(grid, slice, 9);
        ItemStack none = craft(grid, slice, 0);
        boolean seedsOk = one != null && one.itemId == FoodFeature.melonSeeds.id && one.count == 1 && none == null;
        boolean melonOk = melon == null ? nine == null
            : nine != null && nine.itemId == melon.asItem().id && nine.count == 1;
        FOODGameplaySmoke.metric("sliceCraftsSeed", seedsOk);
        FOODGameplaySmoke.metric("nineSlicesCraftMelon", melon == null ? "absent" : melonOk);
        if (!seedsOk) FOODGameplaySmoke.fail("one melon slice did not craft one melon seed: " + one);
        if (!melonOk) FOODGameplaySmoke.fail("nine melon slices did not craft " + (melon == null ? "nothing" : "one melon") + ": " + nine);
        return true;
    }

    private static ItemStack craft(CraftingInventory grid, ItemStack ingredient, int count) {
        for (int slot = 0; slot < grid.size(); slot++) {
            grid.setStack(slot, slot < count ? new ItemStack(ingredient.itemId, 1, 0) : null);
        }
        return CraftingRecipeManager.getInstance().craft(grid);
    }
}
