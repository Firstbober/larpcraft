package com.firstbober.larpcraft.creative.mixin.client;

import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.GameStateListener;
import com.firstbober.larpcraft.creative.GameModeStateS2CPacket;
import com.firstbober.larpcraft.creative.InventorySyncS2CPacket;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;
import org.spongepowered.asm.mixin.Mixin;

/** Applies the server's game mode state to the local player. */
@Mixin(ClientNetworkHandler.class)
abstract class ClientNetworkHandlerMixin implements GameStateListener {
    @Override
    public void onGameState(GameModeStateS2CPacket packet) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = PlayerHelper.getPlayerFromGame();
        if (player != null) packet.applyTo(player);
    }

    @Override
    public void onInventory(InventorySyncS2CPacket packet) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = PlayerHelper.getPlayerFromGame();
        if (player != null) packet.applyTo(player);
    }
}
