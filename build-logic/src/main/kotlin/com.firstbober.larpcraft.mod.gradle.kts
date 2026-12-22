@file:Suppress("UnstableApiUsage")

import com.firstbober.larpcraft.CheckAssetProvenanceTask
import com.firstbober.larpcraft.LarpcraftModExtension
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.publish.tasks.GenerateModuleMetadata
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion

/**
 * Convention for every Babric module (core, features; the smoke module adds com.firstbober.larpcraft.smoke on top).
 *
 * Modules provide `larpcraftMod { modId = ... }`, a `fabric.mod.json`, a `<modId>.mixins.json` and an
 * `assets.provenance.json`. Versions come from gradle/libs.versions.toml.
 */
plugins {
    java
    id("fabric-loom")
    id("babric-loom-extension")
}

// Precompiled plugins cannot use the generated `libs` accessor; go through the extension instead.
val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun version(name: String) = libs.findVersion(name).get().requiredVersion

val mod = extensions.create<LarpcraftModExtension>("larpcraftMod")

group = "com.firstbober.larpcraft"
version = version("larpcraftVersion")
base.archivesName = mod.modId

// Mods compile and run on Java 17; Gradle itself runs on 21 because Fabric Loom requires it.
java {
    toolchain.languageVersion = JavaLanguageVersion.of(17)
    withSourcesJar()
}

pluginManager.apply("com.firstbober.larpcraft.repositories")

dependencies {
    "minecraft"("com.mojang:minecraft:${version("minecraft")}")
    "mappings"("net.glasslauncher:biny:${version("biny")}:v2")
    "modImplementation"("net.fabricmc:fabric-loader:${version("loader")}")
    "modImplementation"(libs.findLibrary("stationapi").get())
    "modImplementation"(libs.findLibrary("glass-config-api").get())

    // Unit tests cover pure rule functions only; JUnit is declared here so every module can add them.
    "testImplementation"(libs.findLibrary("junit-jupiter").get())
    "testRuntimeOnly"(libs.findLibrary("junit-platform-launcher").get())

    // Libraries the game ships with at runtime; present in dev through the loader's classpath.
    "implementation"(libs.findLibrary("guava").get())
    "implementation"(libs.findLibrary("jetbrains-annotations").get())
    "implementation"(libs.findLibrary("log4j-core").get())
    "implementation"(libs.findLibrary("slf4j-api").get())
    "implementation"("org.apache.logging.log4j:log4j-slf4j18-impl:2.17.1")
}

// Loom provides the intermediary itself; anything Babric republishes under this group is for Prism only.
configurations.all { exclude(group = "babric") }

tasks.named<ProcessResources>("processResources") {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") { expand(mapOf("version" to version)) }
}

val checkAssetProvenance = tasks.register<CheckAssetProvenanceTask>("checkAssetProvenance") {
    description = "Fails if a binary asset is missing from assets.provenance.json or vice versa."
    group = "verification"
    modId.set(mod.modId)
    manifest.set(layout.projectDirectory.file("assets.provenance.json"))
    binaryAssets.from(
        fileTree("src/main/resources/assets") {
            exclude("**/*.json", "**/*.lang", "**/*.mcmeta", "**/*.txt")
        },
    )
}
tasks.named("check") { dependsOn(checkAssetProvenance) }

tasks.withType<Jar>().configureEach {
    from(rootProject.layout.projectDirectory.file("LICENSE"))
    from(layout.projectDirectory.file("assets.provenance.json"))
}

tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    failOnNoDiscoveredTests = false
}
tasks.withType<GenerateModuleMetadata>().configureEach { enabled = false }
