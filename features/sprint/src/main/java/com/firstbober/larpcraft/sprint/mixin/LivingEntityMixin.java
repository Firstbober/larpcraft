package com.firstbober.larpcraft.sprint.mixin;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.SprintRules;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Local player: while sprinting, the input-derived acceleration of {@code travel} is 1.30×. b1.7.3 feeds
 * that acceleration through the speed argument of {@code moveNonSolid} in every branch (ground, air, liquid),
 * so scaling that argument is what the 26.4.1 speed attribute does, and existing velocity is untouched.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @ModifyArg(
        method = "travel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;moveNonSolid(FFF)V"
        ),
        index = 2,
        require = 3
    )
    private float larpcraft$sprintSpeed(float speed) {
        if (!SprintConfig.enabled()) return speed;
        if ((Object) this instanceof ClientPlayerEntity player && PlayerDataTracker.isSprinting(player)) {
            return speed * (Abilities.get(player).flying() ? 2 : SprintRules.SPEED_MULTIPLIER);
        }
        return speed;
    }
}
