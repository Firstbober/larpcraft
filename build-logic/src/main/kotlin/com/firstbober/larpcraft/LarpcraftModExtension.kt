package com.firstbober.larpcraft

import org.gradle.api.provider.Property

/** Per-module metadata consumed by the `com.firstbober.larpcraft.mod` convention plugin. */
abstract class LarpcraftModExtension {
    /** Fabric mod id; also the jar base name and resource namespace. */
    abstract val modId: Property<String>
}
