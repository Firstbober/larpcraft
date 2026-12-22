plugins {
    `kotlin-dsl`
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

dependencies {
    implementation(libs.fabric.loom)
    implementation(libs.babric.loom.extension)
}
