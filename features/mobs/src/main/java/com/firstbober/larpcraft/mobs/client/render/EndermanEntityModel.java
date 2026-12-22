package com.firstbober.larpcraft.mobs.client.render;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * The enderman mesh: a head with an inset hat, a slim 12-high body and four 2-wide 30-long limbs, laid out
 * for the 64 x 32 texture. The walk swing is halved and clamped, a carried block raises both arms, and an
 * angry enderman drops its head while the hat stays.
 */
public class EndermanEntityModel extends EntityModel {
    private static final float LIMB_CLAMP = 0.4F;
    private static final float HEAD_Y = -13.0F;
    private static final float ANGRY_HEAD_DROP = 5.0F;

    public final ModelPart head;
    public final ModelPart hat;
    public final ModelPart body;
    public final ModelPart rightArm;
    public final ModelPart leftArm;
    public final ModelPart rightLeg;
    public final ModelPart leftLeg;
    boolean creepy;
    boolean carrying;

    public EndermanEntityModel() {
        this.head = new ModelPart(0, 0);
        this.head.addCuboid(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.0F);
        this.head.setPivot(0.0F, HEAD_Y, 0.0F);
        this.hat = new ModelPart(0, 16);
        this.hat.addCuboid(-4.0F, -8.0F, -4.0F, 8, 8, 8, -0.5F);
        this.hat.setPivot(0.0F, HEAD_Y, 0.0F);
        this.body = new ModelPart(32, 16);
        this.body.addCuboid(-4.0F, 0.0F, -2.0F, 8, 12, 4, 0.0F);
        this.body.setPivot(0.0F, -14.0F, 0.0F);
        this.rightArm = new ModelPart(56, 0);
        this.rightArm.addCuboid(-1.0F, -2.0F, -1.0F, 2, 30, 2, 0.0F);
        this.rightArm.setPivot(-5.0F, -12.0F, 0.0F);
        this.leftArm = new ModelPart(56, 0);
        this.leftArm.mirror = true;
        this.leftArm.addCuboid(-1.0F, -2.0F, -1.0F, 2, 30, 2, 0.0F);
        this.leftArm.setPivot(5.0F, -12.0F, 0.0F);
        this.rightLeg = new ModelPart(56, 0);
        this.rightLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 30, 2, 0.0F);
        this.rightLeg.setPivot(-2.0F, -5.0F, 0.0F);
        this.leftLeg = new ModelPart(56, 0);
        this.leftLeg.mirror = true;
        this.leftLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 30, 2, 0.0F);
        this.leftLeg.setPivot(2.0F, -5.0F, 0.0F);
    }

    @Override
    public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
        this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
        this.head.render(scale);
        this.hat.render(scale);
        this.body.render(scale);
        this.rightArm.render(scale);
        this.leftArm.render(scale);
        this.rightLeg.render(scale);
        this.leftLeg.render(scale);
    }

    @Override
    public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
        this.head.yaw = headYaw / (180.0F / (float) Math.PI);
        this.head.pitch = headPitch / (180.0F / (float) Math.PI);
        this.hat.yaw = this.head.yaw;
        this.hat.pitch = this.head.pitch;
        this.head.pivotY = this.creepy ? HEAD_Y - ANGRY_HEAD_DROP : HEAD_Y;
        float sway = MathHelper.sin(animationProgress * 0.067F) * 0.05F;
        this.rightArm.pitch = clamp(MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * limbDistance + sway);
        this.leftArm.pitch = clamp(MathHelper.cos(limbAngle * 0.6662F) * limbDistance - sway);
        this.rightLeg.pitch = clamp(MathHelper.cos(limbAngle * 0.6662F) * 0.7F * limbDistance);
        this.leftLeg.pitch = clamp(MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * 0.7F * limbDistance);
        float bob = MathHelper.cos(animationProgress * 0.09F) * 0.05F + 0.05F;
        this.rightArm.roll = bob;
        this.leftArm.roll = -bob;
        if (this.carrying) {
            this.rightArm.pitch = -0.5F;
            this.leftArm.pitch = -0.5F;
            this.rightArm.roll = 0.05F;
            this.leftArm.roll = -0.05F;
        }
    }

    private static float clamp(float angle) {
        return angle > LIMB_CLAMP ? LIMB_CLAMP : Math.max(angle, -LIMB_CLAMP);
    }
}
