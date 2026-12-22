package dev.larpest.core.mixin;

import dev.larpest.core.PlayerDamage;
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
    private int larpest$healthBeforeDamage;

    @Inject(method = "damage(Lnet/minecraft/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void larpest$guardDamage(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        larpest$healthBeforeDamage = player.health;
        if (!PlayerDamage.allowed(player, source, amount)) cir.setReturnValue(false);
    }

    @Inject(method = "damage(Lnet/minecraft/entity/Entity;I)Z", at = @At("RETURN"))
    private void larpest$afterDamage(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
        PlayerDamage.post((PlayerEntity) (Object) this, source, amount, larpest$healthBeforeDamage);
    }
}
