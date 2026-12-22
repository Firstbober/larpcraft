package com.firstbober.larpcraft.hunger.mixin;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerRules;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.hunger.VanillaFoods;
import net.minecraft.block.CakeBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps cake slices immediate while applying their food value instead of vanilla health healing. */
@Mixin(CakeBlock.class)
abstract class CakeBlockMixin {
    @Inject(method = "tryEat", at = @At("HEAD"), cancellable = true)
    private void larpcraft$eatSlice(World world, int x, int y, int z, PlayerEntity player, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        ci.cancel();
        if (world.isRemote) return;

        if (!HungerRules.canEat(HungerState.get(player), VanillaFoods.CAKE.alwaysEdible())) return;
        HungerRules.eat(HungerState.get(player), VanillaFoods.CAKE.nutrition(), VanillaFoods.CAKE.saturation());
        int nextMetadata = world.getBlockMeta(x, y, z) + 1;
        if (nextMetadata >= 6) {
            world.setBlock(x, y, z, 0);
        } else {
            world.setBlockMeta(x, y, z, nextMetadata);
            world.setBlockDirty(x, y, z);
        }
    }
}
