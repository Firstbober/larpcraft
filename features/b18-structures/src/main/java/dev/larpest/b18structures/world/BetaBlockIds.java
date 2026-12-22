package dev.larpest.b18structures.world;

import dev.larpest.core.Features;
import dev.larpest.b18structures.Structures;
import dev.larpest.b18structures.gen.BlockKey;
import dev.larpest.b18structures.gen.LootStack;
import dev.larpest.b18structures.gen.LootTables;
import dev.larpest.b18structures.gen.Surface;
import dev.larpest.b18structures.gen.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.Identifier;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Random;

/**
 * Resolves block kinds to Beta block ids at runtime. Vanilla kinds are the vanilla blocks; the two Beta 1.8
 * kinds come from {@code larpest-b18-blocks} by identifier, and the feature stays off while either is missing.
 */
public final class BetaBlockIds {
    static final String PANE_ID = "larpest-b18-blocks:glass_pane";
    static final String BARS_ID = "larpest-b18-blocks:iron_bars";
    private static final Logger LOGGER = LogManager.getLogger("larpest|structures");

    private static Block glassPane;
    private static Block ironBars;
    private static boolean resolved;
    private static boolean loggedMissing;

    private BetaBlockIds() {
    }

    /** Whether both sibling blocks registered; logs once when they did not. */
    public static synchronized boolean resolve() {
        if (resolved) return true;
        glassPane = BlockRegistry.INSTANCE.get(Identifier.of(PANE_ID));
        ironBars = BlockRegistry.INSTANCE.get(Identifier.of(BARS_ID));
        if (glassPane == null || ironBars == null) {
            if (!loggedMissing) {
                LOGGER.warn("{} stays off until larpest-b18-blocks registers {} and {}", Structures.MOD_ID, PANE_ID, BARS_ID);
                loggedMissing = true;
            }
            return false;
        }
        resolved = true;
        return true;
    }

    static int id(BlockKey key) {
        return switch (key) {
            case AIR -> 0;
            case PLANKS -> Block.PLANKS.id;
            case LOG -> Block.LOG.id;
            case FENCE -> Block.FENCE.id;
            case COBWEB -> Block.COBWEB.id;
            case RAIL -> Block.RAIL.id;
            case TORCH -> Block.TORCH.id;
            case SPAWNER -> Block.SPAWNER.id;
            case COBBLESTONE -> Block.COBBLESTONE.id;
            case GRAVEL -> Block.GRAVEL.id;
            case DIRT -> Block.DIRT.id;
            case GLASS_PANE -> glassPane.id;
            case IRON_BARS -> ironBars.id;
            case WOOL -> Block.WOOL.id;
            case DOOR -> Block.DOOR.id;
            case WOODEN_STAIRS -> Block.WOODEN_STAIRS.id;
            case COBBLESTONE_STAIRS -> Block.COBBLESTONE_STAIRS.id;
            case SLAB -> Block.SLAB.id;
            case DOUBLE_SLAB -> Block.DOUBLE_SLAB.id;
            case LADDER -> Block.LADDER.id;
            case BOOKSHELF -> Block.BOOKSHELF.id;
            case CRAFTING_TABLE -> Block.CRAFTING_TABLE.id;
            case FURNACE -> Block.FURNACE.id;
            case CHEST -> Block.CHEST.id;
            case WOODEN_PRESSURE_PLATE -> Block.WOODEN_PRESSURE_PLATE.id;
            case FARMLAND -> Block.FARMLAND.id;
            case WHEAT -> Block.WHEAT.id;
            // Still liquids: Beta's flowing blocks thin out unless a lake of sources feeds them.
            case WATER -> Block.WATER.id;
            case LAVA -> Block.LAVA.id;
        };
    }
}
