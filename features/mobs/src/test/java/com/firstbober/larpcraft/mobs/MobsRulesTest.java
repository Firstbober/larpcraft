package com.firstbober.larpcraft.mobs;

import net.minecraft.block.Block;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobsRulesTest {
    private record Pos(int x, int y, int z) {
    }

    @Test
    void pearlAndStringDropsStayInTheirReferenceRanges() {
        Random pearls = new Random(20261221L);
        Random string = new Random(20261222L);
        Set<Integer> pearlCounts = new HashSet<>();
        Set<Integer> stringCounts = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            int pearlCount = SilverfishRules.pearls(pearls);
            int stringCount = SilverfishRules.string(string);
            assertTrue(pearlCount >= 0 && pearlCount <= 1, "pearl count " + pearlCount);
            assertTrue(stringCount >= 0 && stringCount <= 2, "string count " + stringCount);
            pearlCounts.add(pearlCount);
            stringCounts.add(stringCount);
        }
        assertEquals(Set.of(0, 1), pearlCounts);
        assertEquals(Set.of(0, 1, 2), stringCounts);
    }

    @Test
    void randomTeleportOffsetsStayInsideTheReferenceDistance() {
        Random random = new Random(20261223L);
        for (int i = 0; i < 10_000; i++) {
            double horizontal = EndermanRules.randomHorizontalOffset(random);
            int vertical = EndermanRules.randomVerticalOffset(random);
            assertTrue(horizontal >= -EndermanRules.TELEPORT_REACH && horizontal < EndermanRules.TELEPORT_REACH,
                "horizontal offset " + horizontal);
            assertTrue(vertical >= -EndermanRules.TELEPORT_REACH && vertical < EndermanRules.TELEPORT_REACH,
                "vertical offset " + vertical);
        }
    }

    @Test
    void wakeScanUsesReferenceOrderAndStopsAtTheSeededFind() {
        Set<Pos> infested = Set.of(
            new Pos(0, 0, 0), new Pos(0, 0, 1), new Pos(0, 0, -1), new Pos(1, 0, 0), new Pos(0, 1, 0));
        List<Pos> destroyed = new ArrayList<>();
        int[] coinCalls = {0};

        int count = SilverfishRules.wakeUp(0, 0, 0,
            (x, y, z) -> infested.contains(new Pos(x, y, z)),
            () -> ++coinCalls[0] == 5,
            (x, y, z) -> destroyed.add(new Pos(x, y, z)));

        assertEquals(5, count);
        assertEquals(5, coinCalls[0]);
        assertEquals(List.of(
            new Pos(0, 0, 0), new Pos(0, 0, 1), new Pos(0, 0, -1), new Pos(1, 0, 0), new Pos(0, 1, 0)), destroyed);
    }

    @Test
    void silverfishCallForHelpUsesTheSixteenBlockRadius() {
        assertTrue(SilverfishRules.withinAlertRange(16.0, 0.0, 0.0));
        assertTrue(SilverfishRules.withinAlertRange(8.0, 8.0, 8.0));
        assertFalse(SilverfishRules.withinAlertRange(16.01, 0.0, 0.0));
        assertFalse(SilverfishRules.withinAlertRange(12.0, 12.0, 0.0));
    }

    @Test
    void endermanStareConeAcceptsDirectLookAndRejectsTwentyDegreeMiss() {
        assertTrue(EndermanRules.inStareCone(0.0, 0.0, 1.0, 0.0, 0.0, 10.0));
        double radians = Math.toRadians(20.0);
        assertFalse(EndermanRules.inStareCone(
            0.0, 0.0, 1.0, 10.0 * Math.sin(radians), 0.0, 10.0 * Math.cos(radians)));
    }

    @Test
    void teleportLandingRejectsDangerousBlocksAndWater() {
        Map<Pos, Integer> blocks = new HashMap<>();
        blocks.put(new Pos(0, 1, 0), Block.STONE.id);
        assertTrue(canLand(blocks, 0.5, 2.0, 0.5));

        for (Block hazard : List.of(Block.BEDROCK, Block.FIRE, Block.LAVA, Block.FLOWING_LAVA,
            Block.CACTUS, Block.WATER, Block.FLOWING_WATER)) {
            blocks.put(new Pos(0, 2, 0), hazard.id);
            assertFalse(canLand(blocks, 0.5, 2.0, 0.5), "accepted " + hazard);
            blocks.remove(new Pos(0, 2, 0));
        }

        blocks.put(new Pos(0, 2, 0), Block.WATER.id);
        assertFalse(canLand(blocks, 0.5, 3.0, 0.5), "accepted a water block below the landing");
    }

    private static boolean canLand(Map<Pos, Integer> blocks, double x, double y, double z) {
        return EndermanRules.canLand(
            (blockX, blockY, blockZ) -> blocks.getOrDefault(new Pos(blockX, blockY, blockZ), 0),
            box -> isFree(blocks, box),
            x, y, z, 0.6F, 2.9F);
    }

    private static boolean isFree(Map<Pos, Integer> blocks, Box box) {
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX); x++) {
            for (int y = (int) Math.floor(box.minY); y <= (int) Math.floor(box.maxY); y++) {
                for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ); z++) {
                    int id = blocks.getOrDefault(new Pos(x, y, z), 0);
                    if (id == Block.WATER.id || id == Block.FLOWING_WATER.id
                        || id == Block.LAVA.id || id == Block.FLOWING_LAVA.id || EndermanRules.blocksMotion(id)) return false;
                }
            }
        }
        return true;
    }
}
