plugins {
    id("com.firstbober.larpcraft.mod")
}

larpcraftMod {
    modId = "larpcraft-blocks"
}

// A content jar: it registers blocks and items through StationAPI and consumes no core contract yet. The
// dependency is declared so the jar can adopt one later without a packaging change.
dependencies {
    implementation(project(path = ":core", configuration = "namedElements"))
}
