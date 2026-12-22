package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.FeatureSync;
import net.minecraft.network.packet.login.LoginHelloPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the client's feature flags only to vanilla's two-argument client login hello packet. */
@Mixin(LoginHelloPacket.class)
abstract class LoginHelloPacketMixin {
    @Shadow public byte dimensionId;

    @Inject(method = "<init>(Ljava/lang/String;I)V", at = @At("TAIL"))
    private void larpcraft$writeFeatureFlags(String username, int protocolVersion, CallbackInfo ci) {
        dimensionId = FeatureSync.encode(FeatureSync.activeFeatures());
    }
}
