package com.firstbober.larpcraft.mobs;

import com.firstbober.larpcraft.mobs.block.InfestedBlock;
import com.firstbober.larpcraft.mobs.entity.CaveSpiderEntity;
import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import com.firstbober.larpcraft.mobs.entity.EndermanEntity;
import com.firstbober.larpcraft.mobs.entity.SilverfishEntity;
import com.firstbober.larpcraft.mobs.item.EnderPearlItem;
import com.firstbober.larpcraft.core.Features;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.mine_diver.unsafeevents.listener.ListenerPriority;
import net.minecraft.block.Block;
import net.modificationstation.stationapi.api.event.entity.EntityRegisterEvent;
import net.modificationstation.stationapi.api.event.mod.InitEvent;
import net.modificationstation.stationapi.api.event.registry.BlockRegistryEvent;
import net.modificationstation.stationapi.api.event.registry.ItemRegistryEvent;
import net.modificationstation.stationapi.api.event.worldgen.biome.BiomeModificationEvent;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.util.Identifier;
import net.modificationstation.stationapi.api.worldgen.biome.StationBiome;

import java.util.ArrayList;
import java.util.List;

/**
 * Common entrypoint of Larpcraft Beta 1.8 Mobs: four entities, the pearl item and the infested blocks, all
 * through StationAPI's registries, plus the enderman in every overworld biome's monster list, gated by its
 * {@code Feature → Enabled} toggle.
 *
 * <p>{@code EntityRegisterEvent} is posted once when {@code EntityRegistry} initialises, so the listener
 * must be registered before that: the event bus instantiates entrypoints at pre-init.
 */
public final class MobsFeature {
    public static final String MOD_ID = "larpcraft-mobs";
    private static final String BLOCKS_MOD = "larpcraft-blocks";
    private static final int ENDERMAN_WEIGHT = 1;

    public static final Identifier ENDERMAN = id("enderman");
    public static final Identifier CAVE_SPIDER = id("cave_spider");
    public static final Identifier SILVERFISH = id("silverfish");
    public static final Identifier ENDER_PEARL = id("ender_pearl");

    /** Every infested block in registration order, stone and cobblestone first. */
    public static final List<InfestedBlock> INFESTED = new ArrayList<>();
    public static EnderPearlItem enderPearl;

    public MobsFeature() {
        Features.registerToggle(MOD_ID, MobsConfig::enabled);
    }

    @EventListener
    public static void registerEntities(EntityRegisterEvent event) {
        if (!MobsConfig.enabled()) return;
        event.register(ENDERMAN, EndermanEntity.class);
        event.register(CAVE_SPIDER, CaveSpiderEntity.class);
        event.register(SILVERFISH, SilverfishEntity.class);
        event.register(ENDER_PEARL, EnderPearlEntity.class);
    }

    /**
     * Runs after the other content jars' listeners, so the stone-brick hosts of {@code larpcraft-blocks}
     * exist when that jar is enabled; StationAPI gives each registered block a plain item under its identifier.
     */
    @EventListener(priority = ListenerPriority.LOW)
    public static void registerBlocks(BlockRegistryEvent event) {
        if (!MobsConfig.enabled()) return;
        infested(event, "infested_stone", Block.STONE);
        infested(event, "infested_cobblestone", Block.COBBLESTONE);
        if (!Features.isEnabled(BLOCKS_MOD)) return;
        for (String variant : List.of("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks")) {
            Block host = BlockRegistry.INSTANCE.get(Identifier.of(BLOCKS_MOD + ":" + variant));
            if (host != null) infested(event, "infested_" + variant, host);
        }
    }

    private static void infested(BlockRegistryEvent event, String path, Block host) {
        InfestedBlock block = new InfestedBlock(host);
        block.setTranslationKey(id(path));
        event.register(id(path), block);
        INFESTED.add(block);
    }

    @EventListener
    public static void registerItems(ItemRegistryEvent event) {
        if (!MobsConfig.enabled()) return;
        enderPearl = new EnderPearlItem(ItemRegistry.AUTO_ID);
        enderPearl.setMaxCount(EnderPearlItem.MAX_COUNT);
        enderPearl.setTranslationKey(MOD_ID + ".ender_pearl");
        event.register(ENDER_PEARL, enderPearl);
    }

    /** 26.4.1 lists the enderman in every overworld biome with a monster list, at weight 10 against the spider's 100. */
    @EventListener
    public static void addEndermanToBiomes(BiomeModificationEvent event) {
        if (!MobsConfig.enabled()) return;
        if (event.world.dimension.id != 0) return;
        ((StationBiome) event.biome).addHostileEntity(EndermanEntity.class, ENDERMAN_WEIGHT);
    }

    @EventListener
    public static void init(InitEvent event) {
        if (!MobsConfig.enabled()) return;
        Features.markInitialized(MOD_ID);
    }

    private static Identifier id(String path) {
        return Identifier.of(MOD_ID + ":" + path);
    }
}
