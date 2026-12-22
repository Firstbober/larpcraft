package com.firstbober.larpcraft.creative.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.firstbober.larpcraft.core.GameMode;
import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.GameModes;
import com.firstbober.larpcraft.creative.client.CreativeInventoryScreen;
import com.firstbober.larpcraft.creative.client.SingleplayerCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client-only inventory-key and integrated-chat hooks. */
@Mixin(Minecraft.class)
abstract class CreativeMinecraftMixin {
    @Shadow
    public ClientPlayerEntity player;

    @Shadow
    public World world;

    @ModifyArg(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screen/Screen;)V",
            ordinal = 3
        ),
        index = 0
    )
    private Screen larpcraft$creativeInventory(Screen screen) {
        if (!CreativeConfig.enabled()) return screen;
        if (screen instanceof InventoryScreen && this.player != null && GameModes.get(this.player) == GameMode.CREATIVE) {
            return new CreativeInventoryScreen(this.player);
        }
        return screen;
    }

    @ModifyExpressionValue(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;isWorldRemote()Z",
            ordinal = 0
        )
    )
    private boolean larpcraft$allowSingleplayerChat(boolean remoteWorld) {
        if (!CreativeConfig.enabled()) return remoteWorld;
        return remoteWorld || (this.world != null && this.player != null);
    }

    @Inject(method = "isCommand", at = @At("HEAD"), cancellable = true)
    private void larpcraft$dispatchSingleplayerCommand(String message, CallbackInfoReturnable<Boolean> cir) {
        if (!CreativeConfig.enabled()) return;
        if (message.startsWith("/") && this.world != null && !this.world.isRemote) {
            cir.setReturnValue(SingleplayerCommands.dispatch((Minecraft)(Object)this, message.substring(1)));
        }
    }
}
