package com.firstbober.larpcraft.blocks;

import com.firstbober.larpcraft.core.Features;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.registry.BlockRegistryEvent;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Beta 1.8 building blocks, registered through StationAPI under this jar's namespace when its
 * {@code Feature → Enabled} toggle is on.
 *
 * <p>StationAPI gives every registered block a plain {@code BlockItem} under the block's own identifier, so
 * this jar registers no items itself. A slab needs its own item class and supplies it by implementing
 * {@code CustomBlockItemFactoryProvider} on the block, StationAPI's supported hook for that.
 */
public final class BlocksFeature {
    public static final String MOD_ID = "larpcraft-blocks";

    /** Every block in registration order; the smoke asserts them. */
    public static final List<Block> BLOCKS = new ArrayList<>();
    /**
     * The sprite path of each block that owns one, relative to
     * {@code assets/larpcraft-blocks/stationapi/textures/block/}. Stairs and slabs take their base block's.
     */
    public static final Map<Block, String> TEXTURES = new LinkedHashMap<>();

    public static Block stoneBricks;
    public static Block mossyStoneBricks;
    public static Block crackedStoneBricks;
    public static Block chiseledStoneBricks;
    public static Block stoneBrickStairs;
    public static Block brickStairs;
    public static Block stoneBrickSlab;
    public static Block brickSlab;
    public static Block ironBars;
    public static Block glassPane;
    public static Block fenceGate;
    public static Block vine;
    public static Block melon;
    public static Block redMushroomBlock;
    public static Block brownMushroomBlock;
    public static Block mushroomStem;

    public BlocksFeature() {
        Features.registerToggle(MOD_ID, BlocksConfig::enabled);
    }

    @EventListener
    public static void registerBlocks(BlockRegistryEvent event) {
        if (!BlocksConfig.enabled()) return;
        stoneBricks = stoneBricks("stone_bricks");
        mossyStoneBricks = stoneBricks("mossy_stone_bricks");
        crackedStoneBricks = stoneBricks("cracked_stone_bricks");
        chiseledStoneBricks = stoneBricks("chiseled_stone_bricks");
        // Stairs read their texture from the base block at render time, so they may be built before textures bind.
        stoneBrickStairs = stairs("stone_brick_stairs", stoneBricks);
        brickStairs = stairs("brick_stairs", Block.BRICKS);
        stoneBrickSlab = slab("stone_brick_slab", stoneBricks, 1.5F, 6.0F);
        brickSlab = slab("brick_slab", Block.BRICKS, 2.0F, 6.0F);
        ironBars = pane("iron_bars", Material.METAL, true).setHardness(5.0F).setResistance(6.0F)
            .setSoundGroup(Block.METAL_SOUND_GROUP);
        // 26.4.1 shows the pane item as the glass texture itself, so the pane has no sprite of its own.
        glassPane = register("glass_pane", new PaneBlock(Registry.AUTO_ID, 0, Material.GLASS, false), false)
            .setHardness(0.3F).setSoundGroup(Block.GLASS_SOUND_GROUP);
        fenceGate = register("oak_fence_gate", new FenceGateBlock(Registry.AUTO_ID, 0));
        vine = register("vine", new VineBlock(Registry.AUTO_ID, 0));
        // Melon drops slices and the stem drops itself only with Silk Touch; Beta has neither the slice nor the
        // enchantment, so both drop nothing here and M2b's food jar wires the melon when it adds the item.
        melon = register("melon", new MelonBlock(Registry.AUTO_ID)
            .setHardness(1.0F).setSoundGroup(Block.WOOD_SOUND_GROUP));
        redMushroomBlock = register("red_mushroom_block",
            new CountingDropBlock(Registry.AUTO_ID, 0, Material.WOOD, Block.RED_MUSHROOM.id)
                .setHardness(0.2F).setSoundGroup(Block.WOOD_SOUND_GROUP));
        brownMushroomBlock = register("brown_mushroom_block",
            new CountingDropBlock(Registry.AUTO_ID, 0, Material.WOOD, Block.BROWN_MUSHROOM.id)
                .setHardness(0.2F).setSoundGroup(Block.WOOD_SOUND_GROUP));
        mushroomStem = register("mushroom_stem", new NoDropBlock(Registry.AUTO_ID, 0, Material.WOOD)
            .setHardness(0.2F).setSoundGroup(Block.WOOD_SOUND_GROUP));
    }

    /** Runs after registration on both sides when this jar's feature toggle is enabled. */
    @EventListener
    public static void init(InitEvent event) {
        if (!BlocksConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }

    private static Identifier id(String path) {
        return Identifier.of(MOD_ID + ":" + path);
    }

    private static Block stoneBricks(String path) {
        return register(path, new Block(Registry.AUTO_ID, 0, Material.STONE)
            .setHardness(1.5F).setResistance(6.0F).setSoundGroup(Block.STONE_SOUND_GROUP));
    }

    private static Block stairs(String path, Block base) {
        return register(path, new net.minecraft.block.StairsBlock(Registry.AUTO_ID, base), false);
    }

    /** 26.4.1: a slab has its base block's hardness and blast resistance (stone bricks 1.5/6.0, bricks 2.0/6.0). */
    private static Block slab(String path, Block base, float hardness, float resistance) {
        return register(path, new SlabBlock(Registry.AUTO_ID, base, hardness, resistance), false);
    }

    private static Block pane(String path, Material material, boolean drops) {
        return register(path, new PaneBlock(Registry.AUTO_ID, 0, material, drops));
    }

    private static Block register(String path, Block block) {
        return register(path, block, true);
    }

    /** {@code ownSprite} is false for stairs and slabs: Beta's renderers take their texture from the base block. */
    private static Block register(String path, Block block, boolean ownSprite) {
        block.setTranslationKey(id(path));
        Registry.register(BlockRegistry.INSTANCE, id(path), block);
        BLOCKS.add(block);
        if (ownSprite) TEXTURES.put(block, path);
        return block;
    }
}
