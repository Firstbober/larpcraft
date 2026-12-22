package com.firstbober.larpcraft.creative;

import net.minecraft.network.NetworkHandler;

/** Listener a client mixin adds to the network handler; receives the authority's game mode state. */
public interface GameStateListener {
    void onGameState(GameModeStateS2CPacket packet);

    void onInventory(InventorySyncS2CPacket packet);
}
