package com.firstbober.larpcraft.hunger.mixin;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerServer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Charges successful block breaks on the server. */
@Mixin(ServerPlayerInteractionManager.class)
abstract class ServerPlayerInteractionManagerMixin {
    @Shadow
    public PlayerEntity player;

    @Inject(method = "finishMining", at = @At("RETURN"))
    private void larpcraft$mineExhaustion(int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (!HungerConfig.enabled()) return;
        if (cir.getReturnValue()) HungerServer.addExhaustion(player, 0.005F);
    }
}
