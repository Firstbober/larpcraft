package com.firstbober.larpcraft.creative.mixin.client;

import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.client.CreativeFlight;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies vertical flight controls around LivingEntity's virtual travel call for the local player only. */
@Mixin(LivingEntity.class)
abstract class LivingEntityFlightMixin {
    @Inject(
        method = "tickMovement()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;travel(FF)V", shift = At.Shift.BEFORE)
    )
    private void larpcraft$addFlightInput(CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if ((Object) this instanceof ClientPlayerEntity player) CreativeFlight.beforeTravel(player);
    }

    @Inject(
        method = "tickMovement()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;travel(FF)V", shift = At.Shift.AFTER)
    )
    private void larpcraft$dampFlight(CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if ((Object) this instanceof ClientPlayerEntity player) CreativeFlight.afterTravel(player);
    }
}
