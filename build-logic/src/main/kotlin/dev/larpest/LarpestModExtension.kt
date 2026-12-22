package dev.larpest

import org.gradle.api.provider.Property

/** Per-module metadata consumed by the `dev.larpest.mod` convention plugin. */
abstract class LarpestModExtension {
    /** Fabric mod id; also the jar base name and resource namespace. */
    abstract val modId: Property<String>
}
