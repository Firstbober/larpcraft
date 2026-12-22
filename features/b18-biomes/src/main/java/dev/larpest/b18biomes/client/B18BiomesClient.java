package dev.larpest.b18biomes.client;

import dev.larpest.b18biomes.B18Biomes;
import dev.larpest.b18biomes.MyceliumBlock;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * Binds mycelium's two atlas sprites, stitched by StationAPI's block atlas source from
 * {@code assets/larpest-b18-biomes/stationapi/textures/block/}. The world model is the baked blockstate
 * model; {@code Block#textureId} carries the side sprite for the item icon, as for Beta's own blocks.
 */
public final class B18BiomesClient {
    public B18BiomesClient() {
    }

    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        var terrain = Atlases.getTerrain();
        ((MyceliumBlock) B18Biomes.mycelium).setTextures(
            terrain.addTexture(Identifier.of(B18Biomes.MOD_ID + ":block/mycelium_side")).index,
            terrain.addTexture(Identifier.of(B18Biomes.MOD_ID + ":block/mycelium_top")).index);
    }
}
