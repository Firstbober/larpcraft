pluginManagement {
    includeBuild("build-logic")

    repositories {
        maven("https://maven.glass-launcher.net/babric")
        maven("https://maven.fabricmc.net/")
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle provision the daemon JVM (gradle/gradle-daemon-jvm.properties) and the
    // Java 17 / 25 toolchains if they are not installed locally.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "larpest-backport-in-history"

include("core")
include("features:sprint")
include("features:hunger")
include("features:creative")
include("features:b18-blocks")
include("features:b18-food")
include("features:b18-biomes")
include("features:b18-mobs")
include("features:b18-structures")
include("smoke")
include("pack")
include("tools")
