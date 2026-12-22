package com.firstbober.larpcraft.biomes.client;

import com.firstbober.larpcraft.biomes.BiomesConfig;
import com.firstbober.larpcraft.biomes.BiomesFeature;
import com.firstbober.larpcraft.biomes.MyceliumBlock;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * Binds mycelium's two atlas sprites, stitched by StationAPI's block atlas source from
 * {@code assets/larpcraft-biomes/stationapi/textures/block/}. The world model is the baked blockstate
 * model; {@code Block#textureId} carries the side sprite for the item icon, as for Beta's own blocks.
 */
public final class BiomesClient {
    public BiomesClient() {
    }

    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        if (!BiomesConfig.enabled()) return;
        var terrain = Atlases.getTerrain();
        ((MyceliumBlock) BiomesFeature.mycelium).setTextures(
            terrain.addTexture(Identifier.of(BiomesFeature.MOD_ID + ":block/mycelium_side")).index,
            terrain.addTexture(Identifier.of(BiomesFeature.MOD_ID + ":block/mycelium_top")).index);
    }
}
