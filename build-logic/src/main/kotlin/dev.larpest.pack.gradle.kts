@file:Suppress("UnstableApiUsage")

import dev.larpest.VerifiedDownloadTask
import dev.larpest.larpestAllFeatures
import org.gradle.api.artifacts.VersionCatalogsExtension

/**
 * `pack` module: assembles everything a player installs.
 *
 *   assemblePack  build/pack/mods plus a Prism/MultiMC instance with every Larpest jar installed
 *   zipInstance   the same instance as a zip, for drag-and-drop import
 */
plugins {
    java
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val version = libs.findVersion("larpestVersion").get().requiredVersion

pluginManager.apply("dev.larpest.repositories")

/** Every shipped Larpest module, in dependency order: core plus `larpest.allFeatures`. Keep settings.gradle.kts in sync. */
val modProjects = listOf(":core") + providers.larpestAllFeatures().get().map { ":features:$it" }

// Published jars exactly as a player would download them. StationAPI is one fat jar whose POM also lists
// its modules as separate artifacts, so nothing may be pulled transitively.
val runtimeMods = configurations.create("runtimeMods") {
    isTransitive = false
}

dependencies {
    add("runtimeMods", libs.findLibrary("stationapi").get())
    add("runtimeMods", libs.findLibrary("glass-config-api").get())
    add("runtimeMods", libs.findLibrary("modmenu").get())
}

val prismInstanceZip = tasks.register<VerifiedDownloadTask>("prismInstanceZip") {
    url.set("https://github.com/babric/prism-instance/releases/download/ebff13d/babric-b1.7.3.zip")
    sha256.set("b0f1559193d7378492540ac566d40d0529778d6bc4be9232855184208d3c4632")
    output.set(layout.buildDirectory.file("prism/babric-b1.7.3.zip"))
}

val packMods = layout.buildDirectory.dir("pack/mods")
val instance = layout.buildDirectory.dir("pack/instance")

val syncMods = tasks.register<Sync>("syncMods") {
    group = "larpest"
    description = "Collects every Larpest jar (remapped) and third-party runtime mod into build/pack/mods."
    from(modProjects.map { project(it).tasks.named("remapJar") })
    from(runtimeMods)
    into(packMods)
}

val syncInstance = tasks.register<Sync>("syncInstance") {
    group = "larpest"
    description = "Unpacks the Babric Prism/MultiMC instance into build/pack/instance."
    dependsOn(prismInstanceZip)
    from(provider { zipTree(prismInstanceZip.get().output.get().asFile) })
    into(instance)
    filesMatching("instance.cfg") {
        filter { line -> line.replace(Regex("^name=.*$"), "name=larpest-$version") }
    }
}

val syncInstanceMods = tasks.register<Sync>("syncInstanceMods") {
    group = "larpest"
    description = "Installs build/pack/mods into the instance."
    dependsOn(syncInstance, syncMods)
    from(packMods)
    into(instance.map { it.dir("minecraft/mods") })
}

tasks.register("assemblePack") {
    group = "larpest"
    description = "Assembles build/pack: a mods folder plus a Prism/MultiMC instance with every Larpest jar."
    dependsOn(syncMods, syncInstanceMods)
}

tasks.register<Zip>("zipInstance") {
    group = "larpest"
    description = "Zips the instance for drag-and-drop import into Prism Launcher or MultiMC."
    dependsOn("assemblePack")
    archiveFileName = "larpest-$version-prism-instance.zip"
    destinationDirectory = layout.buildDirectory.dir("distributions")
    from(instance)
}
