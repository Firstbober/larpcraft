package com.firstbober.larpcraft.core.data;

import net.minecraft.nbt.NbtCompound;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One kind of per-player state carried by {@link PlayerData}: how to create, save and load it.
 *
 * <p>A type is a constant of the jar that owns the data, registered once from that jar's static initializer
 * before any player data is read.
 *
 * @param <T> the attachment value
 */
public final class AttachmentType<T> {
    private final String id;
    private final Supplier<T> factory;
    private final Function<T, NbtCompound> write;
    private final BiConsumer<T, NbtCompound> read;

    public AttachmentType(String id, Supplier<T> factory, Function<T, NbtCompound> write, BiConsumer<T, NbtCompound> read) {
        this.id = id;
        this.factory = factory;
        this.write = write;
        this.read = read;
    }

    /** NBT key under the Larpcraft root; unique across registered types. */
    public String id() {
        return id;
    }

    public Supplier<T> factory() {
        return factory;
    }

    public Function<T, NbtCompound> write() {
        return write;
    }

    public BiConsumer<T, NbtCompound> read() {
        return read;
    }
}
