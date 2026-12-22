package com.firstbober.larpcraft.core.data;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-player state that is not vanilla: each {@link AttachmentType} is one value, saved inside the player's
 * own NBT under a Larpcraft root and carried over when the server replaces a player on respawn.
 *
 * <p>Values are created on first access with the type's defaults and exist on both sides of a connection;
 * syncing a value to the other side is the owning contract's job.
 */
public final class PlayerData {
    /** Key of the Larpcraft compound inside the player's NBT. */
    public static final String ROOT_KEY = "larpcraft";

    private static final Map<String, AttachmentType<?>> TYPES = new HashMap<>();

    /** Set by the first access, after which a late registration would silently miss saved data. */
    private static boolean accessed;

    private PlayerData() {
    }

    /**
     * Registers a type before any player data is read. Features with a toggle register after config load.
     */
    public static void register(AttachmentType<?> type) {
        if (accessed) {
            throw new IllegalStateException("Attachment types must be registered before player data is used: " + type.id());
        }
        if (TYPES.putIfAbsent(type.id(), type) != null) {
            throw new IllegalStateException("Duplicate attachment id " + type.id());
        }
    }

    /** The player's value of the type, created with defaults on first access. */
    @SuppressWarnings("unchecked")
    public static <T> T get(PlayerEntity player, AttachmentType<T> type) {
        Map<AttachmentType<?>, Object> attachments = holder(player).larpcraft$attachments();
        T value = (T) attachments.get(type);
        if (value == null) {
            value = type.factory().get();
            attachments.put(type, value);
        }
        return value;
    }

    /** Whether the player's value of the type exists; never creates it. */
    public static boolean has(PlayerEntity player, AttachmentType<?> type) {
        return holder(player).larpcraft$attachments().containsKey(type);
    }

    /** Core mixin hook: {@code PlayerEntity#readNbt}. */
    public static void readNbt(PlayerEntity player, NbtCompound nbt) {
        if (!nbt.contains(ROOT_KEY)) return;
        NbtCompound root = nbt.getCompound(ROOT_KEY);
        Map<AttachmentType<?>, Object> attachments = holder(player).larpcraft$attachments();
        for (AttachmentType<?> type : TYPES.values()) {
            if (root.contains(type.id())) {
                attachments.put(type, readAttachment(type, root.getCompound(type.id())));
            }
        }
    }

    /** Core mixin hook: {@code PlayerEntity#writeNbt}. Writes nothing when no attachment exists yet. */
    public static void writeNbt(PlayerEntity player, NbtCompound nbt) {
        Map<AttachmentType<?>, Object> attachments = holder(player).larpcraft$attachments();
        if (attachments.isEmpty()) return;
        NbtCompound root = new NbtCompound();
        for (Map.Entry<AttachmentType<?>, Object> entry : attachments.entrySet()) {
            root.put(entry.getKey().id(), writeAttachment(entry.getKey(), entry.getValue()));
        }
        nbt.put(ROOT_KEY, root);
    }

    /** Moves every attachment to another instance of the same player (respawn), through its saved form. */
    public static void copyTo(PlayerEntity from, PlayerEntity to) {
        NbtCompound nbt = new NbtCompound();
        writeNbt(from, nbt);
        readNbt(to, nbt);
    }

    private static <T> T readAttachment(AttachmentType<T> type, NbtCompound nbt) {
        T value = type.factory().get();
        type.read().accept(value, nbt);
        return value;
    }

    @SuppressWarnings("unchecked")
    private static <T> NbtCompound writeAttachment(AttachmentType<T> type, Object value) {
        return type.write().apply((T) value);
    }

    private static PlayerDataHolder holder(PlayerEntity player) {
        accessed = true;
        if (!(player instanceof PlayerDataHolder holder)) {
            throw new IllegalStateException(player.getClass().getName() + " is missing the Larpcraft player data mixin");
        }
        return holder;
    }
}
