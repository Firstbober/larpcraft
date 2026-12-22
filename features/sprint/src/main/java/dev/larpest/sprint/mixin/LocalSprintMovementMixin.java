package dev.larpest.sprint.mixin;

import dev.larpest.core.Abilities;
import dev.larpest.core.PlayerDataTracker;
import dev.larpest.sprint.SprintConfig;
import dev.larpest.sprint.SprintLogic;
import dev.larpest.sprint.SprintRules;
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
    private void larpest$sprintDistance(double dx, double dy, double dz, CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        if ((Object) this instanceof ClientPlayerEntity player && !player.world.isRemote) {
            SprintLogic.chargeDistance(player, dx, dz);
        }
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void larpest$sprintJump(CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        if (!((Object) this instanceof ClientPlayerEntity player) || !PlayerDataTracker.isSprinting(player)
            || Abilities.get(player).flying()) return;
        player.velocityX += SprintRules.forwardX(player.yaw, SprintRules.SPRINT_JUMP_IMPULSE);
        player.velocityZ += SprintRules.forwardZ(player.yaw, SprintRules.SPRINT_JUMP_IMPULSE);
        if (!player.world.isRemote) SprintLogic.chargeJump(player);
    }
}
