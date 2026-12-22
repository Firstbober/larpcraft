package com.firstbober.larpcraft.food.mixin;

import com.firstbober.larpcraft.food.FoodConfig;
import com.firstbober.larpcraft.food.FoodFeature;
import net.minecraft.entity.mob.ZombieEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Zombies drop rotten flesh, as Beta 1.8 made them when it added the item; {@code LivingEntity#dropItems}
 * still rolls Beta's uniform 0..2 for it, so no feather drops from a zombie afterwards. The pigman keeps
 * its own {@code getDroppedItemId}.
 */
@Mixin(ZombieEntity.class)
abstract class ZombieEntityMixin {
    @Inject(method = "getDroppedItemId", at = @At("RETURN"), cancellable = true)
    private void larpcraft$dropRottenFlesh(CallbackInfoReturnable<Integer> cir) {
        if (!FoodConfig.enabled()) return;
        cir.setReturnValue(FoodFeature.rottenFlesh.id);
    }
}
