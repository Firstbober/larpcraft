package com.firstbober.larpcraft.smoke.structures;

import com.firstbober.larpcraft.structures.Structures;
import com.firstbober.larpcraft.core.Features;

import java.util.List;

public final class STRUCTURESContentChecks {
    private STRUCTURESContentChecks() { }

    public static List<String> failures() {
        if (!Features.isInitialized("larpcraft-structures")) return List.of();
        boolean blocks = Features.isEnabled("larpcraft-blocks");
        if (blocks != Structures.active()) {
            return List.of("structures listener should be " + (blocks ? "active" : "inactive") + " with blocks loaded=" + blocks);
        }
        return List.of();
    }
}
