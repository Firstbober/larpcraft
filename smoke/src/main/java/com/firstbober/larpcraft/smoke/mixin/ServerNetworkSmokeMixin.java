package com.firstbober.larpcraft.smoke.mixin;

import com.firstbober.larpcraft.smoke.structures.STRUCTURESMultiplayerServerSmoke;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dev-only: carries the structures client's generated digest to its server without broadcasting it. */
@Mixin(ServerPlayNetworkHandler.class)
abstract class ServerNetworkSmokeMixin {
    @Inject(method = "onChatMessage(Lnet/minecraft/network/packet/play/ChatMessagePacket;)V", at = @At("HEAD"), cancellable = true)
    private void larpcraft$captureDigest(ChatMessagePacket packet, CallbackInfo ci) {
        String prefix = STRUCTURESMultiplayerServerSmoke.DIGEST_PREFIX;
        if (packet.chatMessage.startsWith(prefix)) {
            STRUCTURESMultiplayerServerSmoke.clientDigest(packet.chatMessage.substring(prefix.length()));
            ci.cancel();
        }
    }
}
