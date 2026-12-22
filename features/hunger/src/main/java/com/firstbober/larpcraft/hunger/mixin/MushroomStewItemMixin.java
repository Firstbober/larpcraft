package com.firstbober.larpcraft.hunger.mixin;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.Eating;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MushroomStewItem;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Routes stew use into hunger's timed eating lifecycle while preserving its bowl remainder. */
@Mixin(MushroomStewItem.class)
abstract class MushroomStewItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void larpcraft$beginEating(ItemStack stack, World world, PlayerEntity player,
                                     CallbackInfoReturnable<ItemStack> cir) {
        if (!HungerConfig.enabled()) return;
        ItemStack result = Eating.use(stack, world, player);
        if (result != null) cir.setReturnValue(result);
    }
}
