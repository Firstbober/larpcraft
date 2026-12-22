package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.data.PlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class LocalRespawnMixin {
    @Shadow public World world;
    @Shadow public ClientPlayerEntity player;
    @Unique private ClientPlayerEntity larpcraft$oldPlayer;

    @Inject(method = "respawnPlayer", at = @At("HEAD"))
    private void larpcraft$beforeRespawn(boolean worldSpawn, int dimension, CallbackInfo ci) {
        larpcraft$oldPlayer = world.isRemote ? null : player;
    }

    @Inject(method = "respawnPlayer", at = @At("RETURN"))
    private void larpcraft$afterRespawn(boolean worldSpawn, int dimension, CallbackInfo ci) {
        if (larpcraft$oldPlayer != null && larpcraft$oldPlayer != player) {
            PlayerData.copyTo(larpcraft$oldPlayer, player);
        }
        larpcraft$oldPlayer = null;
    }
}
