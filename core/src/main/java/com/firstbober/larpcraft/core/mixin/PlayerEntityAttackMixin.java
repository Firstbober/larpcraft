package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.PlayerAttack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports every melee hit of a player to {@link PlayerAttack}, with the target's velocity around it. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityAttackMixin {
    @Unique
    private Entity larpcraft$target;

    @Unique
    private double larpcraft$targetVx;

    @Unique
    private double larpcraft$targetVy;

    @Unique
    private double larpcraft$targetVz;

    @Inject(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/Entity;I)Z"))
    private void larpcraft$beforeHit(Entity target, CallbackInfo ci) {
        larpcraft$target = target;
        larpcraft$targetVx = target.velocityX;
        larpcraft$targetVy = target.velocityY;
        larpcraft$targetVz = target.velocityZ;
    }

    @Inject(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/Entity;I)Z", shift = At.Shift.AFTER))
    private void larpcraft$afterHit(Entity target, CallbackInfo ci) {
        PlayerAttack.post(new PlayerAttack.Hit((PlayerEntity) (Object) this, larpcraft$target,
            larpcraft$targetVx, larpcraft$targetVy, larpcraft$targetVz,
            target.velocityX, target.velocityY, target.velocityZ));
    }
}
