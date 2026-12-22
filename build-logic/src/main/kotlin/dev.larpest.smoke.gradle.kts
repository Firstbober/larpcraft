@file:Suppress("UnstableApiUsage")

import dev.larpest.larpestFeatures
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import org.gradle.api.artifacts.VersionCatalogsExtension

/**
 * Applied by the `smoke` module on top of `dev.larpest.mod`. Owns everything a smoke run needs, so the
 * module script only names the module:
 *
 *   - the runtime classpath: core plus the feature jars selected by `-Plarpest.features=sprint,hunger`
 *     (default: all three; an empty value boots core alone); sprint is compile-only when not selected
 *   - `LARPEST_SMOKE_MODULES`, the Larpest jars the assertions must see, passed to both run configurations
 *   - the dev-only run configurations
 *       runSmokeServer  dedicated server; the smoke mixins assert after a warm-up and stop the process
 *       runSmokeClient  client title-screen check, then a gameplay world when sprint is selected;
 *                       -Plarpest.display=:99 picks the X display and -Plarpest.smokeFood=true opts
 *                       into the stand-in food integration fixture
 *
 * Runs must be registered before Loom's afterEvaluate, which is why this is its own plugin.
 */
plugins {
    java
}

pluginManager.apply("dev.larpest.mod")

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val display = providers.gradleProperty("larpest.display").orNull
val features = providers.larpestFeatures()
val expectedModules = features.map { list -> (listOf("larpest") + list.map { "larpest-$it" }).joinToString(",") }
// The smoke harness plays a scenario for each of these jars and names their classes even in subsets that leave
// them off the runtime classpath. A jar with its own smoke scenario joins this list.
val scenarioJars = setOf("sprint", "hunger", "creative", "b18-blocks", "b18-food", "b18-biomes", "b18-mobs", "b18-structures")
val gameplayEnabled = features.map { selected -> selected.any(scenarioJars::contains).toString() }
val smokeFood = providers.gradleProperty("larpest.smokeFood")
    .map { value ->
        require(value.equals("true", ignoreCase = true) || value.equals("false", ignoreCase = true)) {
            "Gradle property 'larpest.smokeFood' must be true or false (was '$value')"
        }
        value.toBoolean().toString()
    }
    .orElse("false")
// tools/lp supplies a fresh working directory; regular Loom and IDE runs keep their existing paths.
val smokeRunDirectory = providers.gradleProperty("larpest.smokeRunDirectory").orNull?.let { file(it) }

// Sibling modules are consumed through their `namedElements` configuration: the dev jar with the named
// classes of a dev run. The default runtime variant is the remapped production jar, which is what ships.
dependencies {
    implementation(project(path = ":core", configuration = "namedElements"))
    features.get().forEach { feature ->
        implementation(project(path = ":features:$feature", configuration = "namedElements"))
    }
    scenarioJars.filter { it !in features.get() }.forEach { feature ->
        compileOnly(project(path = ":features:$feature", configuration = "namedElements"))
    }
    // Shipped alongside the Larpest jars; present in dev so GCAPI's ModMenu hook applies like in production.
    "modImplementation"(libs.findLibrary("modmenu").get())
}

// Smoke packages another work package is still writing name classes that may not exist yet; a run leaves them
// out of its compilation with -Plarpest.smokeWip=biomes,mobs (tools/lp smoke passes LARPEST_SMOKE_WIP through).
val packagesInFlight = providers.gradleProperty("larpest.smokeWip").orElse("").get()
    .split(',').map(String::trim).filter(String::isNotEmpty)
tasks.named<JavaCompile>("compileJava") {
    exclude(packagesInFlight.map { "dev/larpest/smoke/$it/**" })
}

extensions.configure<LoomGradleExtensionAPI> {
    runs {
        register("smokeServer") {
            environmentVars.put("LARPEST_SMOKE_MODULES", expectedModules)
            server()
            smokeRunDirectory?.let { runDirectory.set(it) }
        }
        register("smokeClient") {
            client()
            runDirectory.set(smokeRunDirectory ?: layout.projectDirectory.dir("run/client").asFile)
            environmentVars.put("LARPEST_SMOKE_MODULES", expectedModules)
            environmentVars.put("LARPEST_SMOKE_GAMEPLAY", gameplayEnabled)
            environmentVars.put("LARPEST_SMOKE_FOOD", smokeFood)
            display?.let { environmentVars.put("DISPLAY", it) }
        }
    }
}
