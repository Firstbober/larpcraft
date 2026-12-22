package com.firstbober.larpcraft.hunger;

/** Implemented by the client packet handler to receive the server's display-state update. */
public interface HungerStateListener {
    void onHungerState(HungerStateS2CPacket packet);
}
