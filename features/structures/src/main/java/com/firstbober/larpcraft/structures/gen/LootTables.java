package com.firstbober.larpcraft.structures.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The two loot tables of this jar, with 26.4.1's draw rules: each pool rolls its count, a roll is
 * {@code nextInt(totalWeight)} over the entries whose condition passes, lessening by each weight, and a uniform
 * count is inclusive. An entry without a Beta counterpart keeps its weight and yields nothing.
 *
 * <p>The random is {@code java.util.Random}, the LCG behind {@code RandomSource.create(lootTableSeed)}.
 */
public final class LootTables {
    public static final int CHEST_SIZE = 27;

    /** One entry: {@code kind} null yields nothing. {@code min == max} is a constant that draws nothing. */
    record Entry(LootKind kind, int weight, int min, int max) {
        int count(Random random) {
            return min >= max ? min : min + random.nextInt(max - min + 1);
        }
    }

    static final List<Entry> MINESHAFT_FIRST = List.of(
        new Entry(LootKind.GOLDEN_APPLE, 20, 1, 1),
        new Entry(null, 1, 1, 1),
        new Entry(null, 30, 1, 1),
        new Entry(null, 10, 1, 1),
        new Entry(LootKind.IRON_PICKAXE, 5, 1, 1),
        new Entry(null, 5, 0, 0));

    /** Total weight 98 with melon seeds, which yield nothing unless {@code larpcraft-food} is loaded. */
    static final List<Entry> MINESHAFT_SECOND = List.of(
        new Entry(LootKind.IRON_INGOT, 10, 1, 5),
        new Entry(LootKind.GOLD_INGOT, 5, 1, 3),
        new Entry(LootKind.REDSTONE, 5, 4, 9),
        new Entry(LootKind.LAPIS, 5, 4, 9),
        new Entry(LootKind.DIAMOND, 3, 1, 2),
        new Entry(LootKind.COAL, 10, 3, 8),
        new Entry(LootKind.BREAD, 15, 1, 3),
        new Entry(null, 15, 3, 6),
        new Entry(LootKind.MELON_SEEDS, 10, 2, 4),
        new Entry(null, 10, 2, 4),
        new Entry(null, 10, 2, 4));

    /** Total weight 50: the music disc's {@code location_check} never passes, so it is not an entry. */
    static final List<Entry> MINESHAFT_THIRD = List.of(
        new Entry(LootKind.RAIL, 20, 4, 8),
        new Entry(LootKind.POWERED_RAIL, 5, 1, 4),
        new Entry(LootKind.DETECTOR_RAIL, 5, 1, 4),
        new Entry(null, 5, 1, 4),
        new Entry(LootKind.TORCH, 15, 1, 16));

    /** Total weight 107; the spears and horse armours have no Beta counterpart. */
    static final List<Entry> BLACKSMITH = List.of(
        new Entry(LootKind.DIAMOND, 3, 1, 3),
        new Entry(LootKind.IRON_INGOT, 10, 1, 5),
        new Entry(LootKind.GOLD_INGOT, 5, 1, 3),
        new Entry(LootKind.BREAD, 15, 1, 3),
        new Entry(LootKind.APPLE, 15, 1, 3),
        new Entry(LootKind.IRON_PICKAXE, 5, 1, 1),
        new Entry(LootKind.IRON_SWORD, 5, 1, 1),
        new Entry(null, 5, 1, 1),
        new Entry(null, 7, 1, 1),
        new Entry(LootKind.IRON_CHESTPLATE, 5, 1, 1),
        new Entry(LootKind.IRON_HELMET, 5, 1, 1),
        new Entry(LootKind.IRON_LEGGINGS, 5, 1, 1),
        new Entry(LootKind.IRON_BOOTS, 5, 1, 1),
        new Entry(LootKind.OBSIDIAN, 5, 3, 7),
        new Entry(LootKind.SAPLING, 5, 3, 7),
        new Entry(LootKind.SADDLE, 3, 1, 1),
        new Entry(null, 1, 1, 1),
        new Entry(null, 1, 1, 1),
        new Entry(null, 1, 1, 1),
        new Entry(null, 1, 1, 1));

    private LootTables() {
    }

    static int totalWeight(List<Entry> entries) {
        int total = 0;
        for (Entry entry : entries) total += entry.weight();
        return total;
    }

    /** {@code LootPool#addRandomItem}: the entry may yield nothing. */
    static LootStack roll(Random random, List<Entry> entries, boolean melonSeeds) {
        int index = random.nextInt(totalWeight(entries));
        for (Entry entry : entries) {
            index -= entry.weight();
            if (index < 0) {
                if (entry.kind() == null || entry.kind() == LootKind.MELON_SEEDS && !melonSeeds) return null;
                return new LootStack(entry.kind(), entry.count(random));
            }
        }
        throw new IllegalStateException("no entry for roll");
    }

    private static void addRolls(Random random, List<Entry> entries, int rolls, boolean melonSeeds, List<LootStack> out) {
        for (int i = 0; i < rolls; i++) {
            LootStack stack = roll(random, entries, melonSeeds);
            if (stack != null) out.add(stack);
        }
    }

    /**
     * {@code chests/abandoned_mineshaft} for one chest minecart: three pools, then the stacks go into shuffled
     * empty slots and are split while free slots remain ({@code LootTable#fill}).
     *
     * @return 27 slots, null where empty
     */
    public static LootStack[] mineshaft(Random random, boolean melonSeeds) {
        List<LootStack> stacks = new ArrayList<>();
        addRolls(random, MINESHAFT_FIRST, 1, melonSeeds, stacks);
        addRolls(random, MINESHAFT_SECOND, 2 + random.nextInt(3), melonSeeds, stacks);
        addRolls(random, MINESHAFT_THIRD, 3, melonSeeds, stacks);
        return fill(random, stacks);
    }

    /**
     * The blacksmith's chest with Beta's own mechanism, as {@code DungeonFeature} fills a dungeon chest:
     * {@code 3 + nextInt(6)} draws, each written to a random slot of the 27, overwriting what was there.
     */
    public static LootStack[] blacksmith(Random random) {
        LootStack[] slots = new LootStack[CHEST_SIZE];
        int draws = 3 + random.nextInt(6);
        for (int i = 0; i < draws; i++) {
            LootStack stack = roll(random, BLACKSMITH, true);
            if (stack != null) slots[random.nextInt(CHEST_SIZE)] = stack;
        }
        return slots;
    }

    /** {@code LootTable#fill} into an empty container of {@link #CHEST_SIZE} slots. */
    static LootStack[] fill(Random random, List<LootStack> stacks) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < CHEST_SIZE; i++) slots.add(i);
        shuffle(slots, random);
        shuffleAndSplit(stacks, CHEST_SIZE, random);

        LootStack[] contents = new LootStack[CHEST_SIZE];
        for (LootStack stack : stacks) {
            if (slots.isEmpty()) break;
            contents[slots.remove(slots.size() - 1)] = stack;
        }
        return contents;
    }

    /** {@code LootTable#shuffleAndSplitItems}: stacks of more than one are split while free slots remain. */
    private static void shuffleAndSplit(List<LootStack> result, int availableSlots, Random random) {
        List<LootStack> splittable = new ArrayList<>();
        for (int i = result.size() - 1; i >= 0; i--) {
            LootStack stack = result.get(i);
            if (stack.count() > 1) {
                splittable.add(stack);
                result.remove(i);
            }
        }
        // The reference removes from the front while iterating, which reverses nothing: keep insertion order.
        reverse(splittable);

        while (availableSlots - result.size() - splittable.size() > 0 && !splittable.isEmpty()) {
            LootStack stack = splittable.remove(between(random, 0, splittable.size() - 1));
            int remove = between(random, 1, stack.count() / 2);
            LootStack copy = new LootStack(stack.kind(), remove);
            LootStack rest = new LootStack(stack.kind(), stack.count() - remove);
            if (rest.count() > 1 && random.nextBoolean()) splittable.add(rest);
            else result.add(rest);
            if (copy.count() > 1 && random.nextBoolean()) splittable.add(copy);
            else result.add(copy);
        }
        result.addAll(splittable);
        shuffle(result, random);
    }

    /** {@code Mth#nextInt}, inclusive at both ends; equal bounds draw nothing. */
    private static int between(Random random, int min, int max) {
        return min >= max ? min : random.nextInt(max - min + 1) + min;
    }

    /** {@code Util#shuffle}. */
    private static <T> void shuffle(List<T> list, Random random) {
        for (int i = list.size(); i > 1; i--) {
            int swapTo = random.nextInt(i);
            T top = list.get(i - 1);
            list.set(i - 1, list.get(swapTo));
            list.set(swapTo, top);
        }
    }

    private static <T> void reverse(List<T> list) {
        for (int i = 0, j = list.size() - 1; i < j; i++, j--) {
            T tmp = list.get(i);
            list.set(i, list.get(j));
            list.set(j, tmp);
        }
    }
}
