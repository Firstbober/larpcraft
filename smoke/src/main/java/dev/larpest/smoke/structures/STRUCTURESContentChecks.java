package dev.larpest.smoke.structures;

import dev.larpest.b18structures.Structures;
import dev.larpest.core.Features;

import java.util.List;

public final class STRUCTURESContentChecks {
    private STRUCTURESContentChecks() { }

    public static List<String> failures() {
        if (!Features.isInitialized("larpest-b18-structures")) return List.of();
        boolean blocks = Features.isLoaded("larpest-b18-blocks");
        if (blocks != Structures.active()) {
            return List.of("structures listener should be " + (blocks ? "active" : "inactive") + " with blocks loaded=" + blocks);
        }
        return List.of();
    }
}
