package com.firstbober.larpcraft.mobs.client;

import com.firstbober.larpcraft.mobs.MobsConfig;
import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.block.InfestedBlock;
import com.firstbober.larpcraft.mobs.client.render.CaveSpiderEntityRenderer;
import com.firstbober.larpcraft.mobs.client.render.EndermanEntityRenderer;
import com.firstbober.larpcraft.mobs.client.render.SilverfishEntityRenderer;
import com.firstbober.larpcraft.mobs.entity.CaveSpiderEntity;
import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import com.firstbober.larpcraft.mobs.entity.EndermanEntity;
import com.firstbober.larpcraft.mobs.entity.SilverfishEntity;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.ProjectileEntityRenderer;
import net.minecraft.entity.Entity;
import net.modificationstation.stationapi.api.client.event.render.entity.EntityRendererRegisterEvent;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.item.StationRendererItem;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.event.registry.EntityHandlerRegistryEvent;
import net.modificationstation.stationapi.api.event.registry.MobHandlerRegistryEvent;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.Map;

/**
 * When this jar's feature toggle is enabled, the client registers one spawn handler per entity, the renderers
 * and models, the pearl sprite and the infested blocks' sprites.
 *
 * <p>The dispatcher builds its renderer table once, before or after the first texture reload, so the
 * pearl's billboard, which needs the pearl sprite's atlas index, is added as soon as both are known.
 */
public final class MobsClient {
    private static final Identifier PEARL_SPRITE = Identifier.of(MobsFeature.MOD_ID + ":item/ender_pearl");

    /** The dispatcher's live renderer table, or null until it was built. */
    private static Map<Class<? extends Entity>, EntityRenderer> renderers;
    private static boolean pearlSpriteStitched;

    public MobsClient() {
    }

    @EventListener
    public static void registerMobHandlers(MobHandlerRegistryEvent event) {
        if (!MobsConfig.enabled()) return;
        event.register(MobsFeature.ENDERMAN, EndermanEntity::new);
        event.register(MobsFeature.CAVE_SPIDER, CaveSpiderEntity::new);
        event.register(MobsFeature.SILVERFISH, SilverfishEntity::new);
    }

    @EventListener
    public static void registerEntityHandlers(EntityHandlerRegistryEvent event) {
        if (!MobsConfig.enabled()) return;
        event.register(MobsFeature.ENDER_PEARL, (world, x, y, z) -> {
            EnderPearlEntity pearl = new EnderPearlEntity(world);
            pearl.setPosition(x, y, z);
            return pearl;
        });
    }

    @EventListener
    public static void registerRenderers(EntityRendererRegisterEvent event) {
        if (!MobsConfig.enabled()) return;
        event.register(EndermanEntity.class, new EndermanEntityRenderer());
        event.register(CaveSpiderEntity.class, new CaveSpiderEntityRenderer());
        event.register(SilverfishEntity.class, new SilverfishEntityRenderer());
        renderers = event.renderers;
        addPearlRenderer();
    }

    /** The pearl icon is stitched from {@code stationapi/textures/item/}; infested cubes show their host's sprite. */
    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        if (!MobsConfig.enabled()) return;
        ((StationRendererItem) MobsFeature.enderPearl).setTexture(PEARL_SPRITE);
        for (InfestedBlock infested : MobsFeature.INFESTED) {
            Identifier host = BlockRegistry.INSTANCE.getId(infested.host());
            infested.textureId = Atlases.getTerrain().addTexture(Identifier.of(host.namespace + ":block/" + host.path)).index;
        }
        pearlSpriteStitched = true;
        addPearlRenderer();
    }

    private static void addPearlRenderer() {
        if (renderers == null || !pearlSpriteStitched) return;
        ProjectileEntityRenderer renderer = new ProjectileEntityRenderer(MobsFeature.enderPearl.getTextureId(0));
        renderer.setDispatcher(EntityRenderDispatcher.INSTANCE);
        renderers.put(EnderPearlEntity.class, renderer);
    }
}
