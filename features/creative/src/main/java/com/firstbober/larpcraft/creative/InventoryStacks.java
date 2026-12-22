package com.firstbober.larpcraft.creative;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** The 36 main and 4 armour slots of a player inventory, moved between the client and the authority. */
final class InventoryStacks {
    static final int MAIN_SLOTS = 36;
    static final int ARMOR_SLOTS = 4;
    static final int SLOTS = MAIN_SLOTS + ARMOR_SLOTS;

    private InventoryStacks() {
    }

    /** Copies the inventory's slots, main first. */
    static ItemStack[] capture(PlayerInventory inventory) {
        ItemStack[] stacks = new ItemStack[SLOTS];
        System.arraycopy(inventory.main, 0, stacks, 0, MAIN_SLOTS);
        System.arraycopy(inventory.armor, 0, stacks, MAIN_SLOTS, ARMOR_SLOTS);
        return stacks;
    }

    /** Replaces the inventory's slots with these. */
    static void applyTo(ItemStack[] stacks, PlayerInventory inventory) {
        System.arraycopy(stacks, 0, inventory.main, 0, MAIN_SLOTS);
        System.arraycopy(stacks, MAIN_SLOTS, inventory.armor, 0, ARMOR_SLOTS);
    }

    /** Each slot: a presence flag, then the stack as NBT. */
    static void write(ItemStack[] stacks, DataOutputStream output) {
        try {
            for (ItemStack stack : stacks) {
                output.writeBoolean(stack != null);
                if (stack != null) NbtIo.write(stack.writeNbt(new NbtCompound()), output);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ItemStack[] read(DataInputStream input) {
        try {
            ItemStack[] stacks = new ItemStack[SLOTS];
            for (int slot = 0; slot < SLOTS; slot++) {
                stacks[slot] = input.readBoolean() ? new ItemStack(NbtIo.read(input)) : null;
            }
            return stacks;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static int size(ItemStack[] stacks) {
        int size = stacks.length;
        for (ItemStack stack : stacks) {
            if (stack != null) size += 12;
        }
        return size;
    }

    /** Drops empty and unknown stacks and clips a stack to its item's maximum size. */
    static ItemStack sanitized(ItemStack stack) {
        if (stack == null || stack.count <= 0 || !knownItem(stack.itemId)) return null;
        int maximum = stack.getMaxCount();
        if (maximum > 0 && stack.count > maximum) stack.count = maximum;
        return stack;
    }

    /** Vanilla ids: a block below 256, otherwise an entry of the item table. */
    private static boolean knownItem(int id) {
        return id >= 0 && (id < 256 ? id < Block.BLOCKS.length && Block.BLOCKS[id] != null
            : id < Item.ITEMS.length && Item.ITEMS[id] != null);
    }
}
