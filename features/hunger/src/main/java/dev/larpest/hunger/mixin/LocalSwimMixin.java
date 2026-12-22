package dev.larpest.hunger.mixin;

import dev.larpest.hunger.HungerConfig;
import dev.larpest.hunger.HungerServer;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Charges local-player swim distance in singleplayer; multiplayer is charged from accepted server movement. */
@Mixin(PlayerEntity.class)
abstract class LocalSwimMixin {
    @Inject(method = "updateMovementStats", at = @At("HEAD"))
    private void larpest$swimDistance(double dx, double dy, double dz, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        if ((Object) this instanceof ClientPlayerEntity player && !player.world.isRemote) {
            HungerServer.chargeSwim(player, dx, dz);
        }
    }
}
