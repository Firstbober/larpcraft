/**
 * Repositories every module resolves from: Babric/Fabric toolchain, StationAPI and friends, Maven Central.
 *
 * A plugin of its own so the mod, smoke, pack and tools conventions share one declaration; a plain Kotlin
 * helper cannot use the repository DSL.
 */
repositories {
    maven("https://maven.glass-launcher.net/babric")
    maven("https://maven.glass-launcher.net/releases")
    maven("https://maven.glass-launcher.net/snapshots")
    maven("https://maven.fabricmc.net/")
    maven("https://maven.minecraftforge.net/")
    maven("https://jitpack.io/")
    mavenCentral()
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
}
