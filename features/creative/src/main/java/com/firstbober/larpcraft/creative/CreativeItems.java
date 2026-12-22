package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/** Small shared operations for restoring creative stack count and durability after item callbacks. */
public final class CreativeItems {
    private CreativeItems() {
    }

    public static boolean keepsMaterials(PlayerEntity player) {
        return Abilities.get(player).instabuild();
    }

    public static void restore(ItemStack stack, int count, int damage) {
        stack.count = count;
        stack.setDamage(damage);
    }
}
