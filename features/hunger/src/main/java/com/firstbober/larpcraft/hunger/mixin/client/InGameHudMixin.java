package com.firstbober.larpcraft.hunger.mixin.client;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.client.HungerHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the food row after the air row. The second {@code glDisable} of {@code InGameHud#render} ends the
 * status bars, so the food icons share their blending and depth and cover nothing vanilla draws later.
 */
@Mixin(InGameHud.class)
abstract class InGameHudMixin {
    @Shadow
    private Minecraft minecraft;

    @Inject(method = "render(FZII)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glDisable(I)V", ordinal = 1))
    private void larpcraft$renderFood(float tickDelta, boolean screenOpen, int mouseX, int mouseY, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        HungerHud.render((InGameHud) (Object) this, this.minecraft);
    }
}
