package com.firstbober.larpcraft.hunger.mixin;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.Eating;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Routes food-item use into hunger's timed eating lifecycle. */
@Mixin(FoodItem.class)
abstract class FoodItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void larpcraft$beginEating(ItemStack stack, World world, PlayerEntity player,
                                     CallbackInfoReturnable<ItemStack> cir) {
        if (!HungerConfig.enabled()) return;
        ItemStack result = Eating.use(stack, world, player);
        if (result != null) cir.setReturnValue(result);
    }
}
