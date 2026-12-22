package com.firstbober.larpcraft.core;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Codec for the feature flags carried in the client-to-server LoginHelloPacket dimension byte. */
public final class FeatureSync {
    // Append-only wire order: bit 0 sprint, 1 hunger, 2 creative, 3 blocks, 4 food, 5 biomes, 6 mobs, 7 structures.
    private static final List<String> WIRE_ORDER = List.of(
        "larpcraft-sprint",
        "larpcraft-hunger",
        "larpcraft-creative",
        "larpcraft-blocks",
        "larpcraft-food",
        "larpcraft-biomes",
        "larpcraft-mobs",
        "larpcraft-structures"
    );

    private FeatureSync() {
    }

    /** Active feature jars in wire order; core and unrelated modules have no bit in this protocol. */
    public static Set<String> activeFeatures() {
        Set<String> active = new LinkedHashSet<>();
        for (String modId : WIRE_ORDER) {
            if (Features.isInitialized(modId)) active.add(modId);
        }
        return Collections.unmodifiableSet(active);
    }

    /** Encodes the known feature ids; unknown ids have no representation in the eight-bit protocol. */
    public static byte encode(Set<String> activeFeatures) {
        int flags = 0;
        for (int bit = 0; bit < WIRE_ORDER.size(); bit++) {
            if (activeFeatures.contains(WIRE_ORDER.get(bit))) flags |= 1 << bit;
        }
        return (byte) flags;
    }

    /** Decodes a byte without sign-extending the high structures bit. */
    public static Set<String> decode(byte encoded) {
        int flags = Byte.toUnsignedInt(encoded);
        Set<String> active = new LinkedHashSet<>();
        for (int bit = 0; bit < WIRE_ORDER.size(); bit++) {
            if ((flags & (1 << bit)) != 0) active.add(WIRE_ORDER.get(bit));
        }
        return Collections.unmodifiableSet(active);
    }
}
