package com.firstbober.larpcraft.hunger.mixin.client;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.client.HungerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While the local player eats, the first-person item moves toward the mouth: one translation on the
 * camera-space matrix that {@code HeldItemRenderer#render} starts from, wrapped in push/pop. The matrix
 * is untouched when not eating.
 */
@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {
    @Shadow
    private Minecraft minecraft;
    @Unique
    private boolean larpcraft$matrixPushed;

    @Inject(method = "render(F)V", at = @At("HEAD"))
    private void larpcraft$moveItemToMouth(float tickDelta, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        this.larpcraft$matrixPushed = false;
        if (HungerClient.isLocalPlayerEating(this.minecraft.player)) {
            GL11.glPushMatrix();
            GL11.glTranslatef(-0.2F, 0.2F, 0.15F);
            this.larpcraft$matrixPushed = true;
        }
    }

    @Inject(method = "render(F)V", at = @At("TAIL"))
    private void larpcraft$restoreMatrix(float tickDelta, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        if (this.larpcraft$matrixPushed) {
            GL11.glPopMatrix();
            this.larpcraft$matrixPushed = false;
        }
    }
}
