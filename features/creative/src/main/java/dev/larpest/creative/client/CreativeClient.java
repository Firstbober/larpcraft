package dev.larpest.creative.client;

import dev.larpest.creative.CreativeConfig;
import dev.larpest.creative.CreativePackets;
import dev.larpest.creative.mixin.client.ClientPlayerEntityAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;

/** Client entrypoint which routes creative intents through the local multiplayer handler. */
public final class CreativeClient {
    static {
        CreativePackets.client = CreativeClient::sendToServer;
    }

    public CreativeClient() {
    }

    private static void sendToServer(Packet packet) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = PlayerHelper.getPlayerFromGame();
        if (!(player instanceof ClientPlayerEntity clientPlayer)) return;

        Minecraft minecraft = ((ClientPlayerEntityAccessor)(Object)clientPlayer).larpest$getMinecraft();
        ClientNetworkHandler networkHandler = minecraft.getNetworkHandler();
        if (networkHandler != null) networkHandler.sendPacket(packet);
    }
}
