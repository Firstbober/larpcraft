package com.firstbober.larpcraft.sprint;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;
import net.modificationstation.stationapi.api.network.packet.ManagedPacket;
import net.modificationstation.stationapi.api.network.packet.PacketType;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Client → server: the local player started or stopped sprinting.
 *
 * <p>b1.7.3's own {@code PlayerInputC2SPacket} has no sprint field, so this carries the state change alone;
 * movement itself still travels through the vanilla position packets.
 */
public final class SprintC2SPacket extends Packet implements ManagedPacket<SprintC2SPacket> {
    public static final PacketType<SprintC2SPacket> TYPE = PacketType.builder(false, true, SprintC2SPacket::new).build();

    private boolean sprinting;

    public SprintC2SPacket() {
    }

    public SprintC2SPacket(boolean sprinting) {
        this.sprinting = sprinting;
    }

    @Override
    public PacketType<SprintC2SPacket> getType() {
        return TYPE;
    }

    // Packet#read and #write declare no checked exception; a broken stream surfaces as an unchecked one and
    // the connection is dropped, as with any failed packet read.
    @Override
    public void read(DataInputStream input) {
        try {
            sprinting = input.readBoolean();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void write(DataOutputStream output) {
        try {
            output.writeBoolean(sprinting);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void apply(NetworkHandler handler) {
        PlayerEntity player = PlayerHelper.getPlayerFromPacketHandler(handler);
        if (player != null) {
            SprintLogic.setSprinting(player, sprinting);
        }
    }

    @Override
    public int size() {
        return 1;
    }
}
