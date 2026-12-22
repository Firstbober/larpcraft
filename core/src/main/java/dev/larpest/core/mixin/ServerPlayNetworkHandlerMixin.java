package dev.larpest.core.mixin;

import dev.larpest.core.ServerMovement;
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
    private double larpest$startX;

    @Unique
    private double larpest$startY;

    @Unique
    private double larpest$startZ;

    @Unique
    private boolean larpest$wasOnGround;

    @Inject(method = "onPlayerMove", at = @At("HEAD"))
    private void larpest$beforeMove(PlayerMovePacket packet, CallbackInfo ci) {
        larpest$startX = player.x;
        larpest$startY = player.y;
        larpest$startZ = player.z;
        larpest$wasOnGround = player.onGround;
    }

    @Inject(
        method = "onPlayerMove",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/ServerPlayerEntity;handleFall(DZ)V",
            shift = At.Shift.AFTER
        )
    )
    private void larpest$afterMove(PlayerMovePacket packet, CallbackInfo ci) {
        ServerMovement.post(player, player.x - larpest$startX, player.y - larpest$startY,
            player.z - larpest$startZ, larpest$wasOnGround);
    }
}
