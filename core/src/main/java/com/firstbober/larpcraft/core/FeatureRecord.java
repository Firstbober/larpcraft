package com.firstbober.larpcraft.core;

import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.world.WorldProperties;
import net.modificationstation.stationapi.api.event.world.WorldPropertiesEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;

/**
 * Cumulative record of Larpcraft modules a world has been saved with.
 *
 * <p>The record is stored in the world properties' NBT. Missing or disabled modules are reported on load,
 * but this record does not prevent Larpcraft from opening the world or promise that their content survives
 * a later save.
 */
public final class FeatureRecord {
    private static final String KEY = "larpcraftFeatures";

    // WorldProperties are owned by loaded worlds; weak keys let records disappear when worlds close.
    private static final Map<WorldProperties, Set<String>> USED = new WeakHashMap<>();

    @EventListener
    public static void load(WorldPropertiesEvent.Load event) {
        Set<String> used = read(event.nbt.getString(KEY));
        USED.put(event.worldProperties, used);
        List<String> disabled = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String modId : used) {
            if (Features.isInitialized(modId)) continue;
            (Features.isLoaded(modId) ? disabled : missing).add(modId);
        }
        if (!disabled.isEmpty()) {
            Features.LOGGER.warn("This world was saved with Larpcraft features that are disabled now: {}. "
                + "Larpcraft does not reject the world for this reason.", disabled);
        }
        if (!missing.isEmpty()) {
            Features.LOGGER.warn("This world was saved with Larpcraft features that are not installed now: {}. "
                + "Larpcraft does not reject the world for this reason.", missing);
        }
    }

    @EventListener
    public static void save(WorldPropertiesEvent.Save event) {
        String savedRecord = event.nbt.getString(KEY);
        Set<String> used = USED.get(event.worldProperties);
        if (used == null) {
            used = read(savedRecord);
            USED.put(event.worldProperties, used);
        } else if (!savedRecord.isEmpty()) {
            used.addAll(read(savedRecord));
        }
        used.addAll(Features.initialized());
        event.nbt.putString(KEY, String.join(",", used));
    }

    private static Set<String> read(String record) {
        Set<String> used = new TreeSet<>(Arrays.asList(record.split(",")));
        used.remove("");
        return used;
    }
}
