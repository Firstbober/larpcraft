package com.firstbober.larpcraft.creative.mixin;

import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.GameModes;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player starts in the world's default mode. Saved abilities, when there are any, are read right after
 * construction and replace it.
 */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityDefaultMixin {
    @Inject(method = "<init>(Lnet/minecraft/world/World;)V", at = @At("RETURN"))
    private void larpcraft$defaultGameMode(CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        GameModes.applyDefault((PlayerEntity) (Object) this);
    }
}
