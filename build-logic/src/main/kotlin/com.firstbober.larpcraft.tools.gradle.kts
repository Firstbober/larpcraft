@file:Suppress("UnstableApiUsage")

import com.firstbober.larpcraft.AssetWorklistTask
import com.firstbober.larpcraft.VerifiedDownloadTask
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion

/**
 * `tools` module.
 *
 *   reference       download + decompile the behavioural reference into tools/reference/<version>
 *                   (gitignored: Mojang's code never leaves this machine)
 *   assetWorklist   build/reports/asset-worklist.md: every placeholder asset awaiting repaint
 */
plugins {
    java
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val referenceVersion = libs.findVersion("referenceMinecraft").get().requiredVersion
val referenceClasses = layout.buildDirectory.dir("reference/classes-$referenceVersion")
val referenceClientJar = layout.buildDirectory.file("reference/client-$referenceVersion.jar")
val referenceSources = layout.projectDirectory.dir("reference/$referenceVersion")

pluginManager.apply("com.firstbober.larpcraft.repositories")

val vineflower = configurations.create("vineflower")
dependencies {
    add("vineflower", libs.findLibrary("vineflower").get())
}

val downloadReferenceClient = tasks.register<VerifiedDownloadTask>("downloadReferenceClient") {
    group = "com.firstbober.larpcraft"
    description = "Downloads the reference client jar. SHA-256 is pinned."
    url.set("https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar")
    sha256.set("32a48281531d930e37901a7dda4bfa945f4ad92cbd3bd00308bfcc63a52809a1")
    output.set(referenceClientJar)
}

val extractReferenceClasses = tasks.register<Sync>("extractReferenceClasses") {
    group = "com.firstbober.larpcraft"
    description = "Extracts the net/minecraft and com/mojang classes from the reference client jar."
    dependsOn(downloadReferenceClient)
    from(provider { zipTree(referenceClientJar.get().asFile) }) {
        include("net/minecraft/**", "com/mojang/**")
    }
    into(referenceClasses)
    includeEmptyDirs = false
}

val decompileReference = tasks.register<JavaExec>("decompileReference") {
    group = "com.firstbober.larpcraft"
    description = "Decompiles the reference classes with Vineflower into tools/reference/<version>."
    dependsOn(extractReferenceClasses)
    // Class file version 69 (Java 25): run the decompiler on the same JDK generation.
    val referenceJdk = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
    javaLauncher.set(referenceJdk)
    classpath = vineflower
    mainClass = "org.jetbrains.java.decompiler.main.decompiler.ConsoleDecompiler"
    maxHeapSize = "4G"
    inputs.dir(referenceClasses)
    outputs.dir(referenceSources)
    doFirst {
        args(
            "-log=WARN",
            "-thr=${Runtime.getRuntime().availableProcessors()}",
            "-jrt=${referenceJdk.get().metadata.installationPath}",
            referenceClasses.get().asFile.absolutePath,
            referenceSources.asFile.absolutePath,
        )
    }
}

tasks.register("reference") {
    group = "com.firstbober.larpcraft"
    description = "Downloads and decompiles the behavioural reference. Output stays local (gitignored)."
    dependsOn(decompileReference)
}

tasks.register<AssetWorklistTask>("assetWorklist") {
    group = "com.firstbober.larpcraft"
    description = "Lists every placeholder (Mojang-derived) asset awaiting repaint."
    manifests.from(
        rootProject.fileTree(".") {
            include("**/assets.provenance.json")
            exclude("build-logic/**", "**/build/**", "**/.gradle/**")
        },
    )
    report.set(rootProject.layout.buildDirectory.file("reports/asset-worklist.md"))
}
