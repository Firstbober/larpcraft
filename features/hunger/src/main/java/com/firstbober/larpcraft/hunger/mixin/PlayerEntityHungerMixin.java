package com.firstbober.larpcraft.hunger.mixin;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.hunger.HungerServer;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs hunger and its jump exhaustion hook on the authoritative world. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityHungerMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void larpcraft$hungerTick(CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!player.world.isRemote) HungerServer.tick(player);
    }

    /**
     * Vanilla heals one point every 20 ticks in Peaceful. Hunger's tick owns that regeneration, so the
     * vanilla call heals nothing; the method keeps running.
     */
    @ModifyArg(method = "tickMovement", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/player/PlayerEntity;heal(I)V"), index = 0)
    private int larpcraft$ownPeacefulHealing(int amount) {
        if (!HungerConfig.enabled()) return amount;
        return 0;
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void larpcraft$jumpExhaustion(CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!player.world.isRemote && !PlayerDataTracker.isSprinting(player)) {
            HungerServer.addExhaustion(player, 0.05F);
        }
    }
}
