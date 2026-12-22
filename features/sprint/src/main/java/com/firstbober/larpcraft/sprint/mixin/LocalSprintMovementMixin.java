package com.firstbober.larpcraft.sprint.mixin;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.SprintLogic;
import com.firstbober.larpcraft.sprint.SprintRules;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Singleplayer charges actual travel; multiplayer charges accepted position packets on the server. */
@Mixin(PlayerEntity.class)
abstract class LocalSprintMovementMixin {
    @Inject(method = "updateMovementStats", at = @At("HEAD"))
    private void larpcraft$sprintDistance(double dx, double dy, double dz, CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        if ((Object) this instanceof ClientPlayerEntity player && !player.world.isRemote) {
            SprintLogic.chargeDistance(player, dx, dz);
        }
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void larpcraft$sprintJump(CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        if (!((Object) this instanceof ClientPlayerEntity player) || !PlayerDataTracker.isSprinting(player)
            || Abilities.get(player).flying()) return;
        player.velocityX += SprintRules.forwardX(player.yaw, SprintRules.SPRINT_JUMP_IMPULSE);
        player.velocityZ += SprintRules.forwardZ(player.yaw, SprintRules.SPRINT_JUMP_IMPULSE);
        if (!player.world.isRemote) SprintLogic.chargeJump(player);
    }
}
