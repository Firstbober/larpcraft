// Larpest entry points. Module builds: ./gradlew <task>
//   build                        compile + remap + asset provenance check for every module
//   smokeServer                  headless dedicated-server boot with core + all features (asserts, then stops)
//   smokeClient -Plarpest.display=:99   title-screen check + gameplay smoke when sprint is selected
//     Add -Plarpest.smokeFood=true to opt into the stand-in food integration fixture.
//   smokeMatrix                  a headless server boot once per subset of feature jars (38 boots for eight jars)
//   reference                    download + decompile the behavioural reference into tools/reference/
//   assetWorklist                placeholder (Mojang-derived) assets the artist still has to repaint
//   assembleInstance             build/pack: mods/ plus a Prism/MultiMC instance with every Larpest jar

tasks.register("smokeServer") {
    group = "larpest"
    description = "Boots a dedicated server with core + all features, runs smoke assertions, stops."
    dependsOn(":smoke:runSmokeServer")
}

tasks.register("smokeClient") {
    group = "larpest"
    description = "Checks the title screen, then runs the singleplayer gameplay smoke when sprint is selected. Pass -Plarpest.display=:99 to use a virtual display; -Plarpest.smokeFood=true opts into the food fixture."
    dependsOn(":smoke:runSmokeClient")
}

/** The smoke matrix: core alone, every jar alone, every pair of jars, then all of them together, built from
 *  `larpest.allFeatures` in gradle.properties (the one list that also names the pack's modules). A pair is the
 *  smallest combination in which two jars can meet at one hook; larger combinations only repeat those meetings. */
val allFeatures = providers.gradleProperty("larpest.allFeatures").get()
    .split(',').map(String::trim).filter(String::isNotEmpty)
val pairs = allFeatures.indices.flatMap { i -> (i + 1 until allFeatures.size).map { j -> "${allFeatures[i]},${allFeatures[j]}" } }
val featureSubsets = listOf("") + allFeatures + pairs + listOf(allFeatures.joinToString(","))

// Each subset is a separate Gradle invocation: a nested in-process build cannot include build-logic.
val smokeSubsets = featureSubsets.withIndex().map { (index, features) ->
    tasks.register<Exec>("smokeSubset${index}") {
        group = "larpest"
        description = "Boots the dedicated server with core + [${if (features.isEmpty()) "no features" else features}]."
        workingDir = rootDir
        // The runner picks the fixture seed per jar set (the structures fixture needs seed 0) and judges the verdicts.
        commandLine(
            rootProject.file("tools/lp").absolutePath,
            "smoke", "server",
            if (features.isEmpty()) "core" else features,
        )
    }
}

tasks.register("smokeMatrix") {
    group = "larpest"
    description = "Boots the dedicated server once per subset of feature jars and asserts each boot."
    dependsOn(smokeSubsets)
}

tasks.register("reference") {
    group = "larpest"
    description = "Downloads and decompiles the behavioural reference version into tools/reference/."
    dependsOn(":tools:decompileReference")
}

tasks.register("assetWorklist") {
    group = "larpest"
    description = "Writes build/reports/asset-worklist.md listing every placeholder asset awaiting repaint."
    dependsOn(":tools:assetWorklist")
}

tasks.register("assembleInstance") {
    group = "larpest"
    description = "Assembles build/pack: a mods folder and a Prism/MultiMC instance with every Larpest jar."
    dependsOn(":pack:assemblePack", ":pack:zipInstance")
}
