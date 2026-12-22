import org.gradle.api.artifacts.component.ProjectComponentIdentifier

plugins {
    id("com.firstbober.larpcraft.smoke")
}

// Dev-only module: loaded by `gradle smokeServer` / `gradle smokeClient` / `gradle smokeMatrix`. Never shipped.
// Classpath and run configurations live in the plugin; `-Plarpcraft.features=sprint,hunger` picks the feature jars.
larpcraftMod {
    modId = "larpcraft-smoke"
}

// Inspect the exact *named* dependencies used by Loom. No guessing cache hashes, no project jar builds.
val lookupClasses = tasks.register<Sync>("lookupClasses") {
    val external = configurations.compileClasspath.get().incoming.artifactView {
        componentFilter { it !is ProjectComponentIdentifier }
    }.files
    from(provider { external.filter { it.extension == "jar" }.map { zipTree(it) } }) {
        include("net/minecraft/**/*.class", "net/modificationstation/stationapi/**/*.class",
            "net/glasslauncher/mods/gcapi3/**/*.class", "net/danygames2014/modmenu/**/*.class")
    }
    includeEmptyDirs = false
    into(layout.buildDirectory.dir("lookup/classes"))
}

val decompiler = configurations.detachedConfiguration(dependencies.create(libs.vineflower.get()))
tasks.register<JavaExec>("lookupSources") {
    group = "com.firstbober.larpcraft"
    description = "Prepares local named Beta and mod API sources for tools/lp."
    dependsOn(lookupClasses)
    val classes = layout.buildDirectory.dir("lookup/classes")
    val sources = layout.buildDirectory.dir("lookup/sources")
    inputs.dir(classes)
    outputs.dir(sources)
    classpath = decompiler
    javaLauncher.set(javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) })
    mainClass = "org.jetbrains.java.decompiler.main.decompiler.ConsoleDecompiler"
    maxHeapSize = "2G"
    doFirst {
        // A removed class must not survive the next mappings/dependency change.
        sources.get().asFile.deleteRecursively()
        args("-log=WARN", "-thr=4", classes.get().asFile, sources.get().asFile)
    }
}
