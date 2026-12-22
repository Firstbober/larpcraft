plugins {
    id("com.firstbober.larpcraft.mod")
}

larpcraftMod {
    modId = "larpcraft-structures"
}

// A content jar: it builds on core only and reaches sibling jars at runtime through registry lookups.
dependencies {
    implementation(project(path = ":core", configuration = "namedElements"))
}
