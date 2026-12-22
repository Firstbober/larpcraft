package com.firstbober.larpcraft.blocks.client;

import com.firstbober.larpcraft.blocks.BlocksConfig;
import com.firstbober.larpcraft.blocks.BlocksFeature;
import com.firstbober.larpcraft.blocks.MelonBlock;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * When this jar's feature toggle is enabled, binds one atlas sprite to every block that owns a texture.
 * The sprites are stitched by StationAPI's block atlas source from {@code assets/larpcraft-blocks/stationapi/textures/block/};
 * {@code Block#textureId} is only that sprite's index in the atlas, so it is written here, while the atlas
 * is being stitched. Stairs and slabs take their base block's sprite and are not listed.
 */
public final class BlocksClient {
    public BlocksClient() {
    }

    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        if (!BlocksConfig.enabled()) return;
        var terrain = Atlases.getTerrain();
        BlocksFeature.TEXTURES.forEach((block, path) -> {
            if (block instanceof MelonBlock melon) {
                melon.setTextures(
                    terrain.addTexture(Identifier.of(BlocksFeature.MOD_ID + ":block/melon_side")).index,
                    terrain.addTexture(Identifier.of(BlocksFeature.MOD_ID + ":block/melon_top")).index);
            } else {
                block.textureId = terrain.addTexture(Identifier.of(BlocksFeature.MOD_ID + ":block/" + path)).index;
            }
        });
        // 26.4.1's glass pane item is the glass texture; the pane's world model uses the same sprite.
        BlocksFeature.glassPane.textureId = Block.GLASS.textureId;
    }
}
