package com.firstbober.larpcraft.creative.mixin.client;

import com.firstbober.larpcraft.creative.CreativeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Echoes local plain chat lines in an integrated world, where vanilla sends them nowhere. */
@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerChatMixin {
    @Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
    private void larpcraft$echoLocalChat(String message, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        ClientPlayerEntity player = (ClientPlayerEntity)(Object)this;
        if (!player.world.isRemote && !message.startsWith("/")) {
            Minecraft minecraft = ((ClientPlayerEntityAccessor)(Object)player).larpcraft$getMinecraft();
            minecraft.inGameHud.addChatMessage("<" + player.name + "> " + message);
            ci.cancel();
        }
    }
}
