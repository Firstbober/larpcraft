package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Pick block (26.4.1 {@code ServerGamePacketListenerImpl#tryPickItem}) on Beta's inventory layout. */
public final class PickBlock {
    private PickBlock() {
    }

    /**
     * The item a pick request at this block resolves to. A player who cannot create items picks what
     * vanilla b1.7.3 picks: grass gives dirt, the double slab a slab, and bedrock stone.
     */
    public static int targetItem(PlayerEntity player, World world, int x, int y, int z) {
        Block block = Block.BLOCKS[world.getBlockId(x, y, z)];
        // A registered block's item is not its block id: StationAPI gives it its own item registry entry.
        if (Abilities.get(player).instabuild()) return block.asItem().id;
        if (block == Block.GRASS_BLOCK) return Block.DIRT.id;
        if (block == Block.DOUBLE_SLAB) return Block.SLAB.id;
        if (block == Block.BEDROCK) return Block.STONE.id;
        return block.asItem().id;
    }

    /**
     * Puts the item in the player's hand: a matching stack in the hotbar is selected, otherwise one from
     * the main inventory is swapped into the hand, otherwise a player who can create items gets a new one.
     * Returns false when the player has none and cannot create it.
     */
    public static boolean pick(PlayerEntity player, int itemId, int damage) {
        ItemStack[] main = player.inventory.main;
        int hand = player.inventory.selectedSlot;
        for (int slot = 0; slot < 9; slot++) {
            if (matches(main[slot], itemId)) {
                player.inventory.selectedSlot = slot;
                return true;
            }
        }
        if (Abilities.get(player).instabuild()) {
            main[hand] = new ItemStack(itemId, 1, damage);
            return true;
        }
        for (int slot = 9; slot < main.length; slot++) {
            if (matches(main[slot], itemId)) {
                ItemStack swapped = main[hand];
                main[hand] = main[slot];
                main[slot] = swapped;
                return true;
            }
        }
        return false;
    }

    private static boolean matches(ItemStack stack, int itemId) {
        return stack != null && stack.itemId == itemId;
    }
}
