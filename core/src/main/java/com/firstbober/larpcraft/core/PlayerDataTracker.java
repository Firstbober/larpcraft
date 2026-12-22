package com.firstbober.larpcraft.core;

import net.minecraft.entity.Entity;

/**
 * Flags of a player that other players must see, stored in the entity's shared data so vanilla tracking
 * carries them to observers without a packet of our own.
 *
 * <p>Entry 0 of the data tracker is one byte of entity flags. b1.7.3 uses bits 0–2 (fire, sneaking, vehicle);
 * Larpcraft owns bit 3 and up. Writers run on the authoritative side and on the local player's own prediction.
 */
public final class PlayerDataTracker {
    /** Index of the byte of entity flags in the data tracker. */
    public static final int FLAGS_ENTRY = 0;

    /** Bit 3: the entity is sprinting. */
    public static final int SPRINTING_FLAG = 3;

    /** Ticks left in the player's item use; 0 when the player is not using an item. */
    public static final int USE_TICKS_ENTRY = 30;

    private PlayerDataTracker() {
    }

    public static boolean isSprinting(Entity entity) {
        return (entity.getDataTracker().getByte(FLAGS_ENTRY) & (1 << SPRINTING_FLAG)) != 0;
    }

    public static void setSprinting(Entity entity, boolean sprinting) {
        setFlag(entity, SPRINTING_FLAG, sprinting);
    }

    public static int getUseTicks(Entity entity) {
        return entity.getDataTracker().getInt(USE_TICKS_ENTRY);
    }

    public static void setUseTicks(Entity entity, int ticks) {
        entity.getDataTracker().set(USE_TICKS_ENTRY, ticks);
    }

    private static void setFlag(Entity entity, int flag, boolean value) {
        byte flags = entity.getDataTracker().getByte(FLAGS_ENTRY);
        byte updated = value ? (byte) (flags | (1 << flag)) : (byte) (flags & ~(1 << flag));
        if (updated != flags) {
            entity.getDataTracker().set(FLAGS_ENTRY, updated);
        }
    }
}
