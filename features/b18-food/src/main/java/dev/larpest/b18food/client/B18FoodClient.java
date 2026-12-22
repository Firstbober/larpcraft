package dev.larpest.b18food.client;

import dev.larpest.b18food.B18Food;
import dev.larpest.b18food.MelonStem;
import dev.larpest.b18food.MelonStemBlock;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.item.Item;
import net.modificationstation.stationapi.api.client.event.color.block.BlockColorsRegisterEvent;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.client.item.StationRendererItem;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * Binds one GUI-atlas sprite to each of the seven items from {@code stationapi/textures/item/} and the
 * terrain sprite the stem's models draw, then tints the stem per age: 26.4.1 {@code BlockTintSources#stem}
 * for ages 0..7 and {@code BlockColors}' constant for the attached stem.
 */
public final class B18FoodClient {
    public B18FoodClient() {
    }

    @EventListener
    public static void registerTextures(TextureRegisterEvent event) {
        for (Item item : B18Food.ITEMS) {
            String path = ItemRegistry.INSTANCE.getId(item).path;
            ((StationRendererItem) item).setTexture(Identifier.of(B18Food.MOD_ID + ":item/" + path));
        }
        B18Food.melonStem.textureId = Atlases.getTerrain()
            .addTexture(Identifier.of(B18Food.MOD_ID + ":block/melon_stem")).index;
    }

    @EventListener
    public static void registerBlockColors(BlockColorsRegisterEvent event) {
        event.blockColors.registerColorProvider(
            (state, view, pos, tintIndex) -> MelonStem.tint(state.get(MelonStemBlock.AGE)),
            B18Food.melonStem);
    }
}
