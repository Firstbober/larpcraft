package com.firstbober.larpcraft

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

private fun ProviderFactory.commaList(name: String): Provider<List<String>> = gradleProperty(name)
    .map { it.split(',').map(String::trim).filter(String::isNotEmpty) }

/** Every feature jar that exists: `larpcraft.allFeatures` in gradle.properties, the list the smoke matrix and the pack are built from. */
fun ProviderFactory.larpcraftAllFeatures(): Provider<List<String>> = commaList("larpcraft.allFeatures")

/**
 * Feature jars a smoke run puts on its classpath, from `-Plarpcraft.features=sprint,hunger` (subset matrix).
 * Without the flag every jar; an empty value boots core alone.
 */
fun ProviderFactory.larpcraftFeatures(): Provider<List<String>> = commaList("larpcraft.features").orElse(commaList("larpcraft.allFeatures"))
