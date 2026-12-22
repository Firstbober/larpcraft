package com.firstbober.larpcraft.food;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodProperties;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SeedsItem;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.block.BlockItemToggle;
import net.modificationstation.stationapi.api.event.block.BlockEvent;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.registry.AfterBlockAndItemRegisterEvent;
import net.modificationstation.stationapi.api.event.registry.BlockRegistryEvent;
import net.modificationstation.stationapi.api.event.registry.ItemRegistryEvent;

import net.modificationstation.stationapi.api.recipe.CraftingRegistry;
import net.modificationstation.stationapi.api.recipe.SmeltingRegistry;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The Beta 1.8 foods, their melon stem and the three links that make them obtainable, registered through
 * StationAPI under this jar's namespace when its {@code Feature → Enabled} toggle is on.
 *
 * <p>The six foods carry {@link FoodProperties} for {@code larpcraft-hunger} and are inert unless that jar is
 * enabled. The melon slice drop, the stem, the furnace recipes and the zombie drop are world behaviour and
 * need no other jar; the melon itself is reached by identifier when {@code larpcraft-blocks} is enabled.
 */
public final class FoodFeature {
    public static final String MOD_ID = "larpcraft-food";
    public static final String BLOCKS_MOD = "larpcraft-blocks";

    /** 26.4.1 {@code Foods}: nutrition, and saturation = nutrition × modifier × 2; none is meat or always edible. */
    public static final FoodProperties RAW_CHICKEN = new FoodProperties(2, 1.2F, false, false);
    public static final FoodProperties COOKED_CHICKEN = new FoodProperties(6, 7.2F, false, false);
    public static final FoodProperties RAW_BEEF = new FoodProperties(3, 1.8F, false, false);
    public static final FoodProperties STEAK = new FoodProperties(8, 12.8F, false, false);
    public static final FoodProperties MELON_SLICE = new FoodProperties(2, 1.2F, false, false);
    public static final FoodProperties ROTTEN_FLESH = new FoodProperties(4, 0.8F, false, false);

    /** The six foods in the spec's table order. */
    public static final List<Item> FOODS = new ArrayList<>();
    /** The seven items of this jar: the six foods, then the seeds. */
    public static final List<Item> ITEMS = new ArrayList<>();

    public static Item rawChicken;
    public static Item cookedChicken;
    public static Item rawBeef;
    public static Item cookedBeef;
    public static Item melonSlice;
    public static Item rottenFlesh;
    public static Item melonSeeds;
    public static MelonStemBlock melonStem;
    /** {@code larpcraft-blocks:melon} when that jar is installed, else null: the stem then never fruits. */
    public static Block melon;

    public FoodFeature() {
        Features.registerToggle(MOD_ID, FoodConfig::enabled);
    }

    @EventListener
    public static void registerBlocks(BlockRegistryEvent event) {
        if (!FoodConfig.enabled()) return;
        // As Beta's own wheat: instant to break, the crop sound, its own metadata updates (growth reaches
        // clients) and no block statistics.
        MelonStemBlock stem = new MelonStemBlock(Registry.AUTO_ID, 0);
        stem.setHardness(0.0F)
            .setSoundGroup(Block.DIRT_SOUND_GROUP)
            .setTranslationKey(MOD_ID + ".melon_stem")
            .disableTrackingStatistics()
            .ignoreMetaUpdates();
        // StationAPI would give every registered block a plain BlockItem; the stem's item is the seeds below.
        ((BlockItemToggle) stem).disableAutoItemRegistration();
        melonStem = stem;
        Registry.register(BlockRegistry.INSTANCE, id("melon_stem"), melonStem);
    }

    @EventListener
    public static void registerItems(ItemRegistryEvent event) {
        if (!FoodConfig.enabled()) return;
        rawChicken = food("chicken", RAW_CHICKEN);
        cookedChicken = food("cooked_chicken", COOKED_CHICKEN);
        rawBeef = food("beef", RAW_BEEF);
        cookedBeef = food("cooked_beef", STEAK);
        melonSlice = food("melon_slice", MELON_SLICE);
        rottenFlesh = food("rotten_flesh", ROTTEN_FLESH);
        melonSeeds = register("melon_seeds", new SeedsItem(ItemRegistry.AUTO_ID, melonStem.id));
        // 26.4.1 BlockItemIds.MELON_CROP: the stem's item is the seeds, so pick block and block stacks
        // resolve to them and no second item comes into being. Block#asItem reads Beta's own map.
        Item.BLOCK_ITEMS.put(melonStem, melonSeeds);
    }

    /** Food values, the furnace and crafting recipes, and the melon link once every registry is complete. */
    @EventListener
    public static void afterRegister(AfterBlockAndItemRegisterEvent event) {
        if (!FoodConfig.enabled()) return;
        FoodProperties.register(rawChicken, RAW_CHICKEN);
        FoodProperties.register(cookedChicken, COOKED_CHICKEN);
        FoodProperties.register(rawBeef, RAW_BEEF);
        FoodProperties.register(cookedBeef, STEAK);
        FoodProperties.register(melonSlice, MELON_SLICE);
        FoodProperties.register(rottenFlesh, ROTTEN_FLESH);

        // 26.4.1 data/minecraft/recipe/cooked_beef.json and cooked_chicken.json: one in, one out, 200 ticks.
        SmeltingRegistry.addSmeltingRecipe(rawBeef.id, new ItemStack(cookedBeef, 1));
        SmeltingRegistry.addSmeltingRecipe(rawChicken.id, new ItemStack(cookedChicken, 1));

        if (Features.isEnabled(BLOCKS_MOD)) melon = BlockRegistry.INSTANCE.get(Identifier.of(BLOCKS_MOD + ":melon"));
        // melon.json: nine slices, one melon. It is registered before the seed recipe because Beta's shapeless
        // matching takes the first recipe whose ingredients are all present and ignores extra items.
        ItemStack slice = new ItemStack(melonSlice, 1);
        if (melon != null) {
            CraftingRegistry.addShapelessRecipe(new ItemStack(melon.asItem(), 1),
                slice, slice, slice, slice, slice, slice, slice, slice, slice);
        }
        // melon_seeds.json: one slice, one seed.
        CraftingRegistry.addShapelessRecipe(new ItemStack(melonSeeds, 1), melonSlice);
    }

    /** Replaces the melon's own drop with {@code blocks/melon}: a uniform 3..7 slices, each surviving the break's chance. */
    @EventListener
    public static void dropMelonSlices(BlockEvent.BeforeDrop event) {
        if (!FoodConfig.enabled()) return;
        if (event.block != melon || event.world.isRemote) return;
        event.cancel();
        World world = event.world;
        int count = Drops.melonSlices(world.random);
        for (int i = 0; i < count; i++) {
            if (world.random.nextFloat() > event.chance) continue;
            ItemEntity slice = new ItemEntity(world,
                event.x + scatter(world), event.y + scatter(world), event.z + scatter(world),
                new ItemStack(melonSlice, 1));
            slice.pickupDelay = 10;
            world.spawnEntity(slice);
        }
    }

    /** Runs after registration on both sides when this jar's feature toggle is enabled. */
    @EventListener
    public static void init(InitEvent event) {
        if (!FoodConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }

    /** {@code Block#dropStack}'s scatter: uniformly within ±0.35 of the block's centre. */
    private static double scatter(World world) {
        float spread = 0.7F;
        return world.random.nextFloat() * spread + (1.0F - spread) * 0.5;
    }

    private static Item food(String path, FoodProperties properties) {
        Item item = register(path, new ModernFoodItem(ItemRegistry.AUTO_ID, properties));
        FOODS.add(item);
        return item;
    }

    private static Item register(String path, Item item) {
        item.setTranslationKey(MOD_ID + "." + path);
        Registry.register(ItemRegistry.INSTANCE, id(path), item);
        ITEMS.add(item);
        return item;
    }

    private static Identifier id(String path) {
        return Identifier.of(MOD_ID + ":" + path);
    }
}
