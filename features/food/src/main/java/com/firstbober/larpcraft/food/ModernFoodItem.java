package com.firstbober.larpcraft.food;

import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.FoodProperties;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.StackableFoodItem;
import net.minecraft.world.World;

/**
 * One of the six Beta 1.8 foods. Beta's instant heal is 0 and the stack limit 64; the item is inert unless
 * {@code larpcraft-hunger} is installed and enabled. That jar's {@code FoodItem#use} hook owns the timed bite
 * and consumption. Without it nothing happens on use, so no food value, health or stack ever changes.
 */
public class ModernFoodItem extends StackableFoodItem {
    private final FoodProperties properties;

    public ModernFoodItem(int id, FoodProperties properties) {
        super(id, 0, false, 64);
        this.properties = properties;
    }

    /** The item's 26.4.1 {@code Foods} entry; registered with core for {@code larpcraft-hunger}. */
    public FoodProperties properties() {
        return properties;
    }

    @Override
    public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
        if (!Features.isEnabled("larpcraft-hunger")) return stack;
        return super.use(stack, world, user);
    }
}
