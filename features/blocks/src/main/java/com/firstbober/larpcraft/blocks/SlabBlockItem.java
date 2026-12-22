package com.firstbober.larpcraft.blocks;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;

/** A slab item whose damage value is the half it places: 0 bottom, 1 top, as Beta's own slab item does. */
public class SlabBlockItem extends BlockItem {
    /** Built by the block's factory with the item id StationAPI assigns; {@code BlockItemForm} then binds the block. */
    public SlabBlockItem(int id) {
        super(id);
        setMaxDamage(0);
        setHasSubtypes(true);
    }

    @Override
    public int getPlacementMetadata(int damage) {
        return damage & 1;
    }

    @Environment(EnvType.CLIENT)
    @Override
    public int getTextureId(int damage) {
        return getBlock().getTexture(2, damage & 1);
    }

    /** The item's own key plus the half, so the two slab halves can be named separately. */
    @Environment(EnvType.CLIENT)
    @Override
    public String getTranslationKey(ItemStack stack) {
        return super.getTranslationKey(stack) + ((stack.getDamage() & 1) == 1 ? ".top" : ".bottom");
    }
}
