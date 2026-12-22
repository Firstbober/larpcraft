package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.data.PlayerData;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.PlayerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The server builds a new player entity on respawn; Larpcraft's attachments move with the player. */
@Mixin(PlayerManager.class)
abstract class PlayerManagerMixin {
    @Inject(method = "respawnPlayer(Lnet/minecraft/entity/player/ServerPlayerEntity;I)Lnet/minecraft/entity/player/ServerPlayerEntity;", at = @At("RETURN"))
    private void larpcraft$copyPlayerData(ServerPlayerEntity old, int dimensionId, CallbackInfoReturnable<ServerPlayerEntity> cir) {
        PlayerData.copyTo(old, cir.getReturnValue());
    }
}
