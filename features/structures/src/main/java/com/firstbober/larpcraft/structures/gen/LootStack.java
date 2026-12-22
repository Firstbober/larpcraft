package com.firstbober.larpcraft.structures.gen;

/** One rolled stack, before it becomes a Beta {@code ItemStack}. */
public record LootStack(LootKind kind, int count) {
    public LootStack {
        if (count < 1) throw new IllegalArgumentException("count " + count);
    }

    @Override
    public String toString() {
        return kind.toString().toLowerCase(java.util.Locale.ROOT) + "x" + count;
    }
}
