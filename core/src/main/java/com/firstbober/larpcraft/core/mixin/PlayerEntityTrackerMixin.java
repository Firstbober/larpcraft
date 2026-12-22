package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.PlayerDataTracker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the shared item-use entry to every player's data tracker. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityTrackerMixin {
    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void larpcraft$trackItemUse(CallbackInfo ci) {
        ((Entity) (Object) this).getDataTracker().startTracking(PlayerDataTracker.USE_TICKS_ENTRY, 0);
    }
}
