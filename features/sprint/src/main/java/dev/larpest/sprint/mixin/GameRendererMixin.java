package dev.larpest.sprint.mixin;

import dev.larpest.core.Abilities;
import dev.larpest.core.PlayerDataTracker;
import dev.larpest.sprint.SprintConfig;
import dev.larpest.sprint.SprintRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Local player: the camera's field of view widens by 1.15× while sprinting, scaled by the config entry. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Shadow
    private Minecraft client;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void larpest$sprintFov(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (!SprintConfig.enabled()) return;
        LivingEntity camera = client.camera;
        if (!(camera instanceof PlayerEntity player) || camera != client.player) return;
        boolean sprinting = PlayerDataTracker.isSprinting(player);
        boolean flying = Abilities.get(player).flying();
        float scale = SprintConfig.fovEffectScale();
        if (scale == 0 || !sprinting && !flying) return;
        cir.setReturnValue(cir.getReturnValueF() * SprintRules.fovMultiplier(sprinting, flying, scale));
    }
}
