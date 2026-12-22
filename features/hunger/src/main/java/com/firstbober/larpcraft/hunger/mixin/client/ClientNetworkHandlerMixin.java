package com.firstbober.larpcraft.hunger.mixin.client;

import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerState;
import com.firstbober.larpcraft.hunger.HungerStateListener;
import com.firstbober.larpcraft.hunger.HungerStateS2CPacket;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;
import org.spongepowered.asm.mixin.Mixin;

/** Applies the server's display-only hunger values to the local player. */
@Mixin(ClientNetworkHandler.class)
abstract class ClientNetworkHandlerMixin implements HungerStateListener {
    @Override
    public void onHungerState(HungerStateS2CPacket packet) {
        if (!HungerConfig.enabled()) return;
        PlayerEntity player = PlayerHelper.getPlayerFromGame();
        if (player == null) return;

        HungerState state = HungerState.get(player);
        state.food = packet.food();
        state.saturation = packet.saturation();
        state.starved = packet.starved();
    }
}
