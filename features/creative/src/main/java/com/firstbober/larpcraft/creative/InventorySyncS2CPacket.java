package com.firstbober.larpcraft.creative;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.network.packet.ManagedPacket;
import net.modificationstation.stationapi.api.network.packet.PacketType;

import java.io.DataInputStream;
import java.io.DataOutputStream;

/**
 * Server → client: the authority's inventory. It answers a client inventory the authority refused, so a
 * client that forged or mispredicted its slots is put back in step.
 */
public final class InventorySyncS2CPacket extends Packet implements ManagedPacket<InventorySyncS2CPacket> {
    public static final PacketType<InventorySyncS2CPacket> TYPE =
        PacketType.builder(true, false, InventorySyncS2CPacket::new).build();

    private ItemStack[] stacks = new ItemStack[InventoryStacks.SLOTS];

    public InventorySyncS2CPacket() {
    }

    InventorySyncS2CPacket(PlayerInventory inventory) {
        stacks = InventoryStacks.capture(inventory);
    }

    /** Writes the slots into the player's inventory. */
    public void applyTo(PlayerEntity player) {
        InventoryStacks.applyTo(stacks, player.inventory);
    }

    @Override
    public PacketType<InventorySyncS2CPacket> getType() {
        return TYPE;
    }

    @Override
    public void read(DataInputStream input) {
        stacks = InventoryStacks.read(input);
    }

    @Override
    public void write(DataOutputStream output) {
        InventoryStacks.write(stacks, output);
    }

    @Override
    public void apply(NetworkHandler handler) {
        ((GameStateListener) handler).onInventory(this);
    }

    @Override
    public int size() {
        return InventoryStacks.size(stacks);
    }
}
