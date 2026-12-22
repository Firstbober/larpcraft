package com.firstbober.larpcraft.food;

import java.util.random.RandomGenerator;

/** Drop counts of this jar's content, as 26.4.1's loot tables define them without enchantments. */
public final class Drops {
    /** Loot table {@code blocks/melon}: a uniform 3..7 slices. */
    public static final int MELON_MIN = 3;
    public static final int MELON_MAX = 7;
    /** {@code VanillaEntityLoot} zombie pool 1: rotten flesh, a uniform 0..2. */
    public static final int ZOMBIE_FLESH_MAX = 2;

    private Drops() {
    }

    public static int melonSlices(RandomGenerator random) {
        return MELON_MIN + random.nextInt(MELON_MAX - MELON_MIN + 1);
    }

    /**
     * The count {@code LivingEntity#dropItems} rolls for a zombie: Beta's own {@code nextInt(3)} is the same
     * uniform 0..2 as the reference pool, so the jar leaves that roll to vanilla and only names the item.
     */
    public static int zombieFlesh(RandomGenerator random) {
        return random.nextInt(ZOMBIE_FLESH_MAX + 1);
    }
}
