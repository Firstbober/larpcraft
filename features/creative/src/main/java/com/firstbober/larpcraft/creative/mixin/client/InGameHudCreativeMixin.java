package com.firstbober.larpcraft.creative.mixin.client;

import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.client.CreativeHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Hides only the 9x9 health icons; hotbar, crosshair, armour and air textures retain their original sizes. */
@Mixin(InGameHud.class)
abstract class InGameHudCreativeMixin {
    @Shadow private Minecraft minecraft;

    @ModifyArgs(
        method = "render(FZII)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V")
    )
    private void larpcraft$hideHeartIcons(Args args) {
        if (!CreativeConfig.enabled()) return;
        int v = (Integer) args.get(3);
        int width = (Integer) args.get(4);
        if (v == 0 && width == 9 && CreativeHud.hidesHealth(minecraft.player)) {
            args.set(5, 0);
        }
    }
}
