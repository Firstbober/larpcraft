package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.ServerMovement;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reports each accepted movement packet to {@link ServerMovement}, after the server applied it. Rejected
 * movement returns before this hook.
 */
@Mixin(ServerPlayNetworkHandler.class)
abstract class ServerPlayNetworkHandlerMixin {
    @Shadow
    private ServerPlayerEntity player;

    @Unique
    private double larpcraft$startX;

    @Unique
    private double larpcraft$startY;

    @Unique
    private double larpcraft$startZ;

    @Unique
    private boolean larpcraft$wasOnGround;

    @Inject(method = "onPlayerMove", at = @At("HEAD"))
    private void larpcraft$beforeMove(PlayerMovePacket packet, CallbackInfo ci) {
        larpcraft$startX = player.x;
        larpcraft$startY = player.y;
        larpcraft$startZ = player.z;
        larpcraft$wasOnGround = player.onGround;
    }

    @Inject(
        method = "onPlayerMove",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/ServerPlayerEntity;handleFall(DZ)V",
            shift = At.Shift.AFTER
        )
    )
    private void larpcraft$afterMove(PlayerMovePacket packet, CallbackInfo ci) {
        ServerMovement.post(player, player.x - larpcraft$startX, player.y - larpcraft$startY,
            player.z - larpcraft$startZ, larpcraft$wasOnGround);
    }
}
