package dev.larpest

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

private fun ProviderFactory.commaList(name: String): Provider<List<String>> = gradleProperty(name)
    .map { it.split(',').map(String::trim).filter(String::isNotEmpty) }

/** Every feature jar that exists: `larpest.allFeatures` in gradle.properties, the list the smoke matrix and the pack are built from. */
fun ProviderFactory.larpestAllFeatures(): Provider<List<String>> = commaList("larpest.allFeatures")

/**
 * Feature jars a smoke run puts on its classpath, from `-Plarpest.features=sprint,hunger` (subset matrix).
 * Without the flag every jar; an empty value boots core alone.
 */
fun ProviderFactory.larpestFeatures(): Provider<List<String>> = commaList("larpest.features").orElse(commaList("larpest.allFeatures"))
