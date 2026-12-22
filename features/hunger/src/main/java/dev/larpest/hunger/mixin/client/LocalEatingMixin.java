package dev.larpest.hunger.mixin.client;

import dev.larpest.hunger.HungerConfig;
import dev.larpest.hunger.client.HungerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the client eating logic once per tick, after this tick's input was applied and before the
 * authority's {@code PlayerEntity#tick} advances the use counter in singleplayer.
 */
@Mixin(ClientPlayerEntity.class)
abstract class LocalEatingMixin {
    @Shadow
    protected Minecraft minecraft;

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void larpest$tickEating(CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        HungerClient.tick(this.minecraft);
    }
}
