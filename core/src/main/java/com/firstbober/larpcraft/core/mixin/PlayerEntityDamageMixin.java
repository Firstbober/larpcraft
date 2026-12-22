package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.PlayerDamage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets {@link PlayerDamage} veto a player's damage and reports the outcome. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityDamageMixin {
    @Unique
    private int larpcraft$healthBeforeDamage;

    @Inject(method = "damage(Lnet/minecraft/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void larpcraft$guardDamage(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        larpcraft$healthBeforeDamage = player.health;
        if (!PlayerDamage.allowed(player, source, amount)) cir.setReturnValue(false);
    }

    @Inject(method = "damage(Lnet/minecraft/entity/Entity;I)Z", at = @At("RETURN"))
    private void larpcraft$afterDamage(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
        PlayerDamage.post((PlayerEntity) (Object) this, source, amount, larpcraft$healthBeforeDamage);
    }
}
