package com.firstbober.larpcraft.structures.gen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The assemblies asked for so far, keyed by seed, structure and region: the only state the generator keeps. A
 * small LRU, rebuilt identically after eviction, so a chunk that generates later gets the same assembly as
 * the chunk that asked first.
 */
public final class AssemblyCache<T> {
    public record Key(long seed, boolean village, int a, int b) {
    }

    private final Map<Key, Optional<T>> entries;

    public AssemblyCache(int capacity) {
        entries = new LinkedHashMap<>(64, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Key, Optional<T>> eldest) {
                return size() > capacity;
            }
        };
    }

    /** The cached assembly, loading it once; empty when the region holds no structure. */
    public Optional<T> get(Key key, Supplier<Optional<T>> loader) {
        synchronized (entries) {
            Optional<T> cached = entries.get(key);
            if (cached == null) {
                cached = loader.get();
                entries.put(key, cached);
            }
            return cached;
        }
    }

    public boolean contains(Key key) {
        synchronized (entries) {
            return entries.containsKey(key);
        }
    }

    public int size() {
        synchronized (entries) {
            return entries.size();
        }
    }
}
