package dev.larpest.b18blocks.client;

import dev.larpest.b18blocks.B18Blocks;
import dev.larpest.b18blocks.MelonBlock;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * Binds one atlas sprite to every block of this jar that owns a texture. The sprites are stitched by
 * StationAPI's block atlas source from {@code assets/larpest-b18-blocks/stationapi/textures/block/};
 * {@code Block#textureId} is only that sprite's index in the atlas, so it is written here, while the atlas
 * is being stitched. Stairs and slabs take their base block's sprite and are not listed.
 */
public final class B18BlocksClient {
    public B18BlocksClient() {
    }

    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        var terrain = Atlases.getTerrain();
        B18Blocks.TEXTURES.forEach((block, path) -> {
            if (block instanceof MelonBlock melon) {
                melon.setTextures(
                    terrain.addTexture(Identifier.of(B18Blocks.MOD_ID + ":block/melon_side")).index,
                    terrain.addTexture(Identifier.of(B18Blocks.MOD_ID + ":block/melon_top")).index);
            } else {
                block.textureId = terrain.addTexture(Identifier.of(B18Blocks.MOD_ID + ":block/" + path)).index;
            }
        });
        // 26.4.1's glass pane item is the glass texture; the pane's world model uses the same sprite.
        B18Blocks.glassPane.textureId = Block.GLASS.textureId;
    }
}
