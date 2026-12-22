package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.GameMode;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.modificationstation.stationapi.api.event.world.WorldPropertiesEvent;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The game mode a world starts its new players in, a separate persisted setting that defaults to survival.
 *
 * <p>The value travels in the world properties' own NBT through StationAPI's load and save events, so no
 * world-format mixin is needed.
 */
public final class WorldDefaults {
    private static final String KEY = "larpcraftDefaultGameMode";

    private static final Map<WorldProperties, GameMode> BY_PROPERTIES = new IdentityHashMap<>();

    public WorldDefaults() {
    }

    @EventListener
    public static void load(WorldPropertiesEvent.Load event) {
        if (!CreativeConfig.enabled()) return;
        GameMode mode = CreativeRules.parse(event.nbt.getString(KEY));
        if (mode != null) BY_PROPERTIES.put(event.worldProperties, mode);
    }

    @EventListener
    public static void save(WorldPropertiesEvent.Save event) {
        if (!CreativeConfig.enabled()) return;
        GameMode mode = BY_PROPERTIES.get(event.worldProperties);
        event.nbt.putString(KEY, (mode == null ? GameMode.SURVIVAL : mode).name().toLowerCase(Locale.ROOT));
    }

    /** The default mode of this world; survival until a command sets one. */
    public static GameMode get(World world) {
        GameMode mode = BY_PROPERTIES.get(world.getProperties());
        return mode == null ? GameMode.SURVIVAL : mode;
    }

    /** Sets the default; the world's next save persists it. */
    public static void set(World world, GameMode mode) {
        BY_PROPERTIES.put(world.getProperties(), mode);
    }
}
