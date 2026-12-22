package dev.larpest.creative.mixin.client;

import dev.larpest.creative.client.CreativeFlight;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Detects local jump-key edges before ClientPlayerEntity refreshes its movement input. */
@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerFlightMixin {
    @Inject(method = "tickMovement()V", at = @At("HEAD"))
    private void larpest$trackFlightInput(CallbackInfo ci) {
        CreativeFlight.tick((ClientPlayerEntity) (Object) this);
    }
}
