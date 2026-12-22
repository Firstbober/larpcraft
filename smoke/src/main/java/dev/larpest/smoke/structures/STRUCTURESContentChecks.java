package dev.larpest.smoke.structures;

import dev.larpest.structures.Structures;
import dev.larpest.core.Features;

import java.util.List;

public final class STRUCTURESContentChecks {
    private STRUCTURESContentChecks() { }

    public static List<String> failures() {
        if (!Features.isInitialized("larpest-structures")) return List.of();
        boolean blocks = Features.isEnabled("larpest-blocks");
        if (blocks != Structures.active()) {
            return List.of("structures listener should be " + (blocks ? "active" : "inactive") + " with blocks loaded=" + blocks);
        }
        return List.of();
    }
}
