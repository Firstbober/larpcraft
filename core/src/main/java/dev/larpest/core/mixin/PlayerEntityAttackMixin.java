package dev.larpest.core.mixin;

import dev.larpest.core.PlayerAttack;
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
    private Entity larpest$target;

    @Unique
    private double larpest$targetVx;

    @Unique
    private double larpest$targetVy;

    @Unique
    private double larpest$targetVz;

    @Inject(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/Entity;I)Z"))
    private void larpest$beforeHit(Entity target, CallbackInfo ci) {
        larpest$target = target;
        larpest$targetVx = target.velocityX;
        larpest$targetVy = target.velocityY;
        larpest$targetVz = target.velocityZ;
    }

    @Inject(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/Entity;I)Z", shift = At.Shift.AFTER))
    private void larpest$afterHit(Entity target, CallbackInfo ci) {
        PlayerAttack.post(new PlayerAttack.Hit((PlayerEntity) (Object) this, larpest$target,
            larpest$targetVx, larpest$targetVy, larpest$targetVz,
            target.velocityX, target.velocityY, target.velocityZ));
    }
}
