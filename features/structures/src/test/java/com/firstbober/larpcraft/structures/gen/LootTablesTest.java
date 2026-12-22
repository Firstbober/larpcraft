package com.firstbober.larpcraft.structures.gen;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rules 15 and 22: each entry comes up in the share of its weight, counts stay in range, "none" never yields. */
class LootTablesTest {
    private static final int ROLLS = 100_000;
    private static final double TOLERANCE = 0.012;

    private static Map<LootKind, Integer> shares(List<LootTables.Entry> entries, boolean melonSeeds) {
        Map<LootKind, Integer> counts = new EnumMap<>(LootKind.class);
        Random random = new Random(3);
        for (int i = 0; i < ROLLS; i++) {
            LootStack stack = LootTables.roll(random, entries, melonSeeds);
            if (stack != null) counts.merge(stack.kind(), 1, Integer::sum);
        }
        return counts;
    }

    private static void assertShares(Map<LootKind, Integer> counts, List<LootTables.Entry> entries, boolean melonSeeds) {
        int total = LootTables.totalWeight(entries);
        int yieldingWeight = 0;
        for (LootTables.Entry entry : entries) {
            if (entry.kind() == null || entry.kind() == LootKind.MELON_SEEDS && !melonSeeds) continue;
            yieldingWeight += entry.weight();
            assertEquals(entry.weight() / (double) total, counts.getOrDefault(entry.kind(), 0) / (double) ROLLS, TOLERANCE, entry.kind().toString());
        }
        // The rest of the rolls yielded nothing: entries without a Beta counterpart keep their weight.
        int yielded = counts.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(yieldingWeight / (double) total, yielded / (double) ROLLS, TOLERANCE);
    }

    @Test
    void mineshaftPoolsMatchTheirWeights() {
        assertShares(shares(LootTables.MINESHAFT_FIRST, false), LootTables.MINESHAFT_FIRST, false);
        assertShares(shares(LootTables.MINESHAFT_SECOND, true), LootTables.MINESHAFT_SECOND, true);
        assertShares(shares(LootTables.MINESHAFT_SECOND, false), LootTables.MINESHAFT_SECOND, false);
        assertShares(shares(LootTables.MINESHAFT_THIRD, false), LootTables.MINESHAFT_THIRD, false);
        assertEquals(71, LootTables.totalWeight(LootTables.MINESHAFT_FIRST));
        assertEquals(98, LootTables.totalWeight(LootTables.MINESHAFT_SECOND));
        assertEquals(50, LootTables.totalWeight(LootTables.MINESHAFT_THIRD));
        assertEquals(107, LootTables.totalWeight(LootTables.BLACKSMITH));
    }

    @Test
    void blacksmithPoolMatchesItsWeights() {
        assertShares(shares(LootTables.BLACKSMITH, false), LootTables.BLACKSMITH, false);
    }

    @Test
    void countsStayWithinTheirRanges() {
        Random random = new Random(5);
        Map<LootKind, int[]> seen = new EnumMap<>(LootKind.class);
        List<List<LootTables.Entry>> pools = List.of(LootTables.MINESHAFT_FIRST, LootTables.MINESHAFT_SECOND, LootTables.MINESHAFT_THIRD, LootTables.BLACKSMITH);
        for (int i = 0; i < ROLLS; i++) {
            for (List<LootTables.Entry> pool : pools) {
                LootStack stack = LootTables.roll(random, pool, true);
                if (stack == null) continue;
                int[] range = seen.computeIfAbsent(stack.kind(), kind -> new int[]{Integer.MAX_VALUE, 0});
                range[0] = Math.min(range[0], stack.count());
                range[1] = Math.max(range[1], stack.count());
            }
        }
        assertEquals(1, seen.get(LootKind.GOLDEN_APPLE)[0]);
        assertEquals(1, seen.get(LootKind.GOLDEN_APPLE)[1]);
        assertEquals(1, seen.get(LootKind.TORCH)[0]);
        assertTrue(seen.get(LootKind.TORCH)[1] > 8 && seen.get(LootKind.TORCH)[1] <= 16);
        assertEquals(4, seen.get(LootKind.RAIL)[0]);
        assertEquals(8, seen.get(LootKind.RAIL)[1]);
        assertEquals(2, seen.get(LootKind.MELON_SEEDS)[0]);
        assertEquals(4, seen.get(LootKind.MELON_SEEDS)[1]);
        assertEquals(3, seen.get(LootKind.SAPLING)[0]);
        assertEquals(7, seen.get(LootKind.SAPLING)[1]);
        assertEquals(1, seen.get(LootKind.IRON_INGOT)[0]);
        assertEquals(5, seen.get(LootKind.IRON_INGOT)[1]);
        assertEquals(1, seen.get(LootKind.DIAMOND)[0]);
        assertEquals(3, seen.get(LootKind.DIAMOND)[1]);
    }

    @Test
    void melonSeedsYieldOnlyWithTheFoodJar() {
        Random random = new Random(11);
        for (int i = 0; i < ROLLS; i++) {
            LootStack stack = LootTables.roll(random, LootTables.MINESHAFT_SECOND, false);
            assertFalse(stack != null && stack.kind() == LootKind.MELON_SEEDS);
        }
        Random withSeeds = new Random(11);
        boolean seen = false;
        for (int i = 0; i < ROLLS; i++) {
            LootStack stack = LootTables.roll(withSeeds, LootTables.MINESHAFT_SECOND, true);
            seen |= stack != null && stack.kind() == LootKind.MELON_SEEDS;
        }
        assertTrue(seen);
    }

    @Test
    void mineshaftChestsFillShuffledSlotsWithinTwentySeven() {
        Random random = new Random(13);
        boolean melonSeedsSeen = false;
        boolean appleSeen = false;
        boolean[] slotUsed = new boolean[LootTables.CHEST_SIZE];
        for (int i = 0; i < 20_000; i++) {
            LootStack[] slots = LootTables.mineshaft(random, i % 2 == 0);
            assertEquals(LootTables.CHEST_SIZE, slots.length);
            int filled = 0;
            for (int slot = 0; slot < slots.length; slot++) {
                LootStack stack = slots[slot];
                if (stack == null) continue;
                filled++;
                slotUsed[slot] = true;
                assertFalse(stack.kind() == LootKind.MELON_SEEDS && i % 2 != 0, "melon seeds without the food jar");
                melonSeedsSeen |= stack.kind() == LootKind.MELON_SEEDS;
                appleSeen |= stack.kind() == LootKind.GOLDEN_APPLE;
            }
            assertTrue(filled <= LootTables.CHEST_SIZE, filled + " stacks");
        }
        assertTrue(melonSeedsSeen);
        assertTrue(appleSeen);
        for (boolean used : slotUsed) assertTrue(used, "slots are shuffled across the chest");
    }

    @Test
    void blacksmithChestsHoldThreeToEightDraws() {
        Random random = new Random(17);
        boolean sawFew = false, sawMany = false, saddle = false;
        for (int i = 0; i < 20_000; i++) {
            LootStack[] slots = LootTables.blacksmith(random);
            assertEquals(LootTables.CHEST_SIZE, slots.length);
            int filled = 0;
            for (LootStack stack : slots) {
                if (stack == null) continue;
                filled++;
                LootTables.Entry entry = LootTables.BLACKSMITH.stream().filter(e -> e.kind() == stack.kind()).findFirst().orElse(null);
                assertTrue(entry != null, stack.toString());
                assertTrue(stack.count() >= entry.min() && stack.count() <= entry.max(), stack.toString());
                saddle |= stack.kind() == LootKind.SADDLE;
            }
            // Draws may land on the same slot or yield nothing, so a chest holds at most the draws.
            assertTrue(filled <= 8, filled + " stacks");
            sawFew |= filled <= 4;
            sawMany |= filled == 8;
        }
        assertTrue(sawFew && sawMany, "draws spread over 3 to 8");
        assertTrue(saddle);
    }
}
