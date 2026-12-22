plugins {
    id("dev.larpest.mod")
}

larpestMod {
    modId = "larpest-b18-structures"
}

// A content jar: it builds on core only and reaches sibling jars at runtime through registry lookups.
dependencies {
    implementation(project(path = ":core", configuration = "namedElements"))
}
