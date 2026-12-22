package com.firstbober.larpcraft.food.client;

import com.firstbober.larpcraft.food.FoodConfig;
import com.firstbober.larpcraft.food.FoodFeature;
import com.firstbober.larpcraft.food.MelonStem;
import com.firstbober.larpcraft.food.MelonStemBlock;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.item.Item;
import net.modificationstation.stationapi.api.client.event.color.block.BlockColorsRegisterEvent;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.item.StationRendererItem;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * When this jar's feature toggle is enabled, binds one GUI-atlas sprite to each of the seven items from
 * {@code stationapi/textures/item/} and the terrain sprite the stem's models draw, then tints the stem per age: 26.4.1 {@code BlockTintSources#stem}
 * for ages 0..7 and {@code BlockColors}' constant for the attached stem.
 */
public final class FoodClient {
    public FoodClient() {
    }

    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        if (!FoodConfig.enabled()) return;
        for (Item item : FoodFeature.ITEMS) {
            String path = ItemRegistry.INSTANCE.getId(item).path;
            ((StationRendererItem) item).setTexture(Identifier.of(FoodFeature.MOD_ID + ":item/" + path));
        }
        FoodFeature.melonStem.textureId = Atlases.getTerrain()
            .addTexture(Identifier.of(FoodFeature.MOD_ID + ":block/melon_stem")).index;
    }

    @EventListener
    public static void registerBlockColors(BlockColorsRegisterEvent event) {
        if (!FoodConfig.enabled()) return;
        event.blockColors.registerColorProvider(
            (state, view, pos, tintIndex) -> MelonStem.tint(state.get(MelonStemBlock.AGE)),
            FoodFeature.melonStem);
    }
}
