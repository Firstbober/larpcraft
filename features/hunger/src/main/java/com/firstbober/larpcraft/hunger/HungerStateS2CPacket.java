package com.firstbober.larpcraft.hunger;

import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.network.packet.ManagedPacket;
import net.modificationstation.stationapi.api.network.packet.PacketType;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Server → client: display hunger level, saturation, and starvation status. */
public final class HungerStateS2CPacket extends Packet implements ManagedPacket<HungerStateS2CPacket> {
    public static final PacketType<HungerStateS2CPacket> TYPE =
        PacketType.builder(true, false, HungerStateS2CPacket::new).build();

    private int food;
    private float saturation;
    private boolean starved;

    public HungerStateS2CPacket() {
    }

    public HungerStateS2CPacket(int food, float saturation, boolean starved) {
        this.food = food;
        this.saturation = saturation;
        this.starved = starved;
    }

    public int food() {
        return food;
    }

    public float saturation() {
        return saturation;
    }

    public boolean starved() {
        return starved;
    }

    @Override
    public PacketType<HungerStateS2CPacket> getType() {
        return TYPE;
    }

    @Override
    public void read(DataInputStream input) {
        try {
            food = input.readUnsignedByte();
            saturation = input.readFloat();
            starved = input.readBoolean();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void write(DataOutputStream output) {
        try {
            output.writeByte(food);
            output.writeFloat(saturation);
            output.writeBoolean(starved);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void apply(NetworkHandler handler) {
        if (!HungerConfig.enabled()) return;
        ((HungerStateListener) handler).onHungerState(this);
    }

    @Override
    public int size() {
        return 6;
    }
}
