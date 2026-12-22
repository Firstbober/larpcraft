package com.firstbober.larpcraft.creative.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.firstbober.larpcraft.creative.CreativeBreak;
import com.firstbober.larpcraft.creative.CreativeConfig;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Singleplayer instant break through vanilla's own immediate path, without its timed progress and re-break
 * delay. The manager's client field is inherited and cannot be shadowed, so the local player comes from
 * StationAPI's player helper.
 */
@Mixin(SingleplayerInteractionManager.class)
abstract class SingleplayerInteractionManagerCreativeMixin {
    @ModifyExpressionValue(
        method = "attackBlock(IIII)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/Block;getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F")
    )
    private float larpcraft$instantBreakHardness(float hardness) {
        if (!CreativeConfig.enabled()) return hardness;
        PlayerEntity player = PlayerHelper.getPlayerFromGame();
        return player != null && CreativeBreak.canBreakInstantly(player) ? 1.0F : hardness;
    }

    @Inject(method = "processBlockBreakingAction(IIII)V", at = @At("HEAD"), cancellable = true)
    private void larpcraft$breakDuringProcessing(int x, int y, int z, int side, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = PlayerHelper.getPlayerFromGame();
        if (player == null || !CreativeBreak.canBreakInstantly(player)) return;

        if (player.world.getBlockId(x, y, z) != 0) {
            ((SingleplayerInteractionManager) (Object) this).breakBlock(x, y, z, side);
        }
        ci.cancel();
    }
}
