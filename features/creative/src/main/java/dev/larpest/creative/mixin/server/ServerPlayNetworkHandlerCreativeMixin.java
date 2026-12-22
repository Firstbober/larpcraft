package dev.larpest.creative.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.larpest.core.Abilities;
import dev.larpest.creative.CreativeConfig;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the existing server floating check accept players whose own ability grants flight. */
@Mixin(ServerPlayNetworkHandler.class)
abstract class ServerPlayNetworkHandlerCreativeMixin {
    @Shadow private ServerPlayerEntity player;

    @ModifyExpressionValue(
        method = "onPlayerMove(Lnet/minecraft/network/packet/play/PlayerMovePacket;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/server/MinecraftServer;flightEnabled:Z", opcode = Opcodes.GETFIELD)
    )
    private boolean larpest$allowMayFly(boolean flightEnabled) {
        if (!CreativeConfig.enabled()) return flightEnabled;
        return flightEnabled || Abilities.get(player).mayFly();
    }
}
