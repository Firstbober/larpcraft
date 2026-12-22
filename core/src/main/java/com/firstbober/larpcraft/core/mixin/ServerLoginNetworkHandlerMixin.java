package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.FeatureMismatch;
import com.firstbober.larpcraft.core.FeatureSync;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rejects differing feature sets before StationAPI's blocking registry sync starts. */
@Mixin(ServerLoginNetworkHandler.class)
abstract class ServerLoginNetworkHandlerMixin {
    @Shadow public abstract void disconnect(String reason);

    @Inject(
        method = "accept(Lnet/minecraft/network/packet/login/LoginHelloPacket;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void larpcraft$rejectFeatureMismatch(LoginHelloPacket packet, CallbackInfo ci) {
        FeatureMismatch mismatch = FeatureMismatch.between(
            FeatureSync.activeFeatures(), FeatureSync.decode(packet.dimensionId)
        );
        if (mismatch.isEmpty()) return;

        disconnect(mismatch.reason());
        ci.cancel();
    }
}
