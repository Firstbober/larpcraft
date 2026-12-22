package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.Commands;
import com.firstbober.larpcraft.core.ServerCommandContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.Command;
import net.minecraft.server.command.ServerCommandHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Offers every server command line to the {@link Commands} roots before b1.7.3's fixed chain. */
@Mixin(ServerCommandHandler.class)
abstract class ServerCommandHandlerMixin {
    @Shadow
    private MinecraftServer server;

    @Inject(method = "executeCommand", at = @At("HEAD"), cancellable = true)
    private void larpcraft$dispatch(Command command, CallbackInfo ci) {
        if (Commands.dispatch(command.commandAndArgs, new ServerCommandContext(server, command.output))) ci.cancel();
    }
}
