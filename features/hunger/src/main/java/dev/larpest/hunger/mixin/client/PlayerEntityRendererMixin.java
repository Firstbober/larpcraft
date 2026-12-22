package dev.larpest.hunger.mixin.client;

import dev.larpest.hunger.HungerConfig;
import dev.larpest.core.PlayerDataTracker;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Eating pose of a rendered player (third person, remote players) while the shared use counter is positive:
 * the right arm is raised as when holding an item and the head rolls slightly toward it. Vanilla assigns
 * its arm and sneaking flags first; the pose is applied right before the superclass renders the model and
 * the head roll is restored right after, so a player that is not eating renders exactly as before.
 */
@Mixin(PlayerEntityRenderer.class)
abstract class PlayerEntityRendererMixin {
    /** Head roll of the eating pose, in radians. */
    @Unique
    private static final float larpest$EAT_HEAD_ROLL = 0.2F;

    @Shadow
    private BipedEntityModel bipedModel;
    @Shadow
    private BipedEntityModel armor1;
    @Shadow
    private BipedEntityModel armor2;
    @Unique
    private boolean larpest$eatingPose;

    @Inject(method = "render(Lnet/minecraft/entity/player/PlayerEntity;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/LivingEntityRenderer;render(Lnet/minecraft/entity/LivingEntity;DDDFF)V"))
    private void larpest$startEatingPose(PlayerEntity player, double x, double y, double z, float yaw, float tickDelta, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        this.larpest$eatingPose = PlayerDataTracker.getUseTicks(player) > 0;
        if (!this.larpest$eatingPose) return;
        this.bipedModel.rightArmPose = true;
        this.armor1.rightArmPose = true;
        this.armor2.rightArmPose = true;
        this.larpest$rollHeads(larpest$EAT_HEAD_ROLL);
    }

    @Inject(method = "render(Lnet/minecraft/entity/player/PlayerEntity;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/LivingEntityRenderer;render(Lnet/minecraft/entity/LivingEntity;DDDFF)V", shift = At.Shift.AFTER))
    private void larpest$endEatingPose(PlayerEntity player, double x, double y, double z, float yaw, float tickDelta, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        if (this.larpest$eatingPose) {
            this.larpest$rollHeads(-larpest$EAT_HEAD_ROLL);
            this.larpest$eatingPose = false;
        }
    }

    @Unique
    private void larpest$rollHeads(float roll) {
        this.bipedModel.head.roll += roll;
        this.bipedModel.hat.roll += roll;
        this.armor1.head.roll += roll;
        this.armor2.head.roll += roll;
    }
}
