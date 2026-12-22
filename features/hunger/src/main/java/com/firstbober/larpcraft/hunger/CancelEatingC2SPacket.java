package com.firstbober.larpcraft.hunger;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;
import net.modificationstation.stationapi.api.network.packet.ManagedPacket;
import net.modificationstation.stationapi.api.network.packet.PacketType;

import java.io.DataInputStream;
import java.io.DataOutputStream;

/** Client → server: stop the current authoritative food use. */
public final class CancelEatingC2SPacket extends Packet implements ManagedPacket<CancelEatingC2SPacket> {
    public static final PacketType<CancelEatingC2SPacket> TYPE =
        PacketType.builder(false, true, CancelEatingC2SPacket::new).build();

    public CancelEatingC2SPacket() {
    }

    @Override
    public PacketType<CancelEatingC2SPacket> getType() {
        return TYPE;
    }

    @Override
    public void read(DataInputStream input) {
    }

    @Override
    public void write(DataOutputStream output) {
    }

    @Override
    public void apply(NetworkHandler handler) {
        if (!HungerConfig.enabled()) return;
        PlayerEntity player = PlayerHelper.getPlayerFromPacketHandler(handler);
        if (player != null) Eating.cancel(player);
    }

    @Override
    public int size() {
        return 0;
    }
}
