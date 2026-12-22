package com.firstbober.larpcraft.blocks;

import java.util.random.RandomGenerator;

/** Drop counts of the Beta 1.8 blocks, as 26.4.1's loot tables define them without enchantments. */
public final class Drops {
    /** Loot table {@code blocks/melon}: a uniform 3..7. */
    public static final int MELON_MIN = 3;
    public static final int MELON_MAX = 7;
    /**
     * Loot tables {@code red_mushroom_block} and {@code brown_mushroom_block}: a uniform -6..2 limited to at
     * least 0. Of the nine equally likely draws seven clamp to nothing, so one mushroom and two each occur at 1/9.
     */
    public static final int CAP_MIN = -6;
    public static final int CAP_MAX = 2;

    private Drops() {
    }

    public static int melon(RandomGenerator random) {
        return MELON_MIN + random.nextInt(MELON_MAX - MELON_MIN + 1);
    }

    public static int mushroomCap(RandomGenerator random) {
        return Math.max(0, CAP_MIN + random.nextInt(CAP_MAX - CAP_MIN + 1));
    }
}
