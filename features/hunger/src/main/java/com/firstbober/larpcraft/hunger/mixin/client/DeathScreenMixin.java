package com.firstbober.larpcraft.hunger.mixin.client;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.client.util.ScreenScaler;
import net.modificationstation.stationapi.mixin.gui.client.ScreenAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Names starvation as the cause of death: one line between the doubled title and the score line of the
 * vanilla death screen. Only while the player that died starved.
 */
@Mixin(DeathScreen.class)
abstract class DeathScreenMixin {
    @Inject(method = "render(IIF)V", at = @At("TAIL"))
    private void larpcraft$renderStarvation(int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!HungerConfig.enabled()) return;
        Minecraft minecraft = ((ScreenAccessor) (Object) this).getMinecraft();
        if (minecraft.player == null || !HungerState.get(minecraft.player).starved) return;

        ScreenScaler scaler = new ScreenScaler(minecraft.options, minecraft.displayWidth, minecraft.displayHeight);
        ((DrawContext) (Object) this).drawCenteredTextWithShadow(
            minecraft.textRenderer,
            TranslationStorage.getInstance().get("larpcraft-hunger.death.starved"),
            scaler.getScaledWidth() / 2, 80, 0xFFFFFF);
    }
}
