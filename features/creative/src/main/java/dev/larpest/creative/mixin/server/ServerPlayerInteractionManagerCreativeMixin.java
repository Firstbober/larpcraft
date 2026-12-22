package dev.larpest.creative.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.larpest.creative.CreativeBreak;
import dev.larpest.creative.CreativeConfig;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;


/** Makes the existing authoritative start action take its immediate tryBreakBlock branch. */
@Mixin(ServerPlayerInteractionManager.class)
abstract class ServerPlayerInteractionManagerCreativeMixin {
    @Shadow public PlayerEntity player;

    @ModifyExpressionValue(
        method = "onBlockBreakingAction(IIII)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/Block;getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F")
    )
    private float larpest$instantBreakHardness(float hardness) {
        if (!CreativeConfig.enabled()) return hardness;
        return CreativeBreak.canBreakInstantly(player) ? 1.0F : hardness;
    }
}
