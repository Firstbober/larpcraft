plugins {
    id("com.firstbober.larpcraft.mod")
}

larpcraftMod {
    modId = "larpcraft-creative"
}

// Sibling modules are consumed through their `namedElements` configuration: the dev jar with the named
// classes of a dev run. The default runtime variant is the remapped production jar, which is what ships.
dependencies {
    implementation(project(path = ":core", configuration = "namedElements"))
}
