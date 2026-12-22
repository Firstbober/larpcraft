package com.firstbober.larpcraft.smoke.mixin;

import com.firstbober.larpcraft.core.FeatureMismatch;
import com.firstbober.larpcraft.smoke.ToggleMultiplayerServerSmoke;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dev-only: observes the early feature-mismatch disconnect before a player can be admitted. */
@Mixin(ServerLoginNetworkHandler.class)
abstract class ServerLoginSmokeMixin {
    @Inject(method = "disconnect(Ljava/lang/String;)V", at = @At("HEAD"))
    private void larpcraft$observeMismatchDisconnect(String reason, CallbackInfo ci) {
        if (reason != null && reason.startsWith(FeatureMismatch.PREFIX)) {
            ToggleMultiplayerServerSmoke.loginRejected(reason);
        }
    }
}
