package com.firstbober.larpcraft.biomes;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RavinesTest {
    private static final int CHUNK = 32768;
    private static final byte STONE = VanillaBlocks.STONE;

    @Test
    void aboutOneSourceChunkInAHundredStartsARavine() {
        // 102 on the fixture seed: the band of 100 +/- 20 is the spec's.
        int count = starts(BiomeFixture.SEED, 50).size();
        assertTrue(count >= 80 && count <= 120, "starts per 100 x 100 source chunks: " + count);
    }

    @Test
    void startsFollowTheLargeFeatureSeedStreamOfTheThirdCarver() {
        long seed = BiomeFixture.SEED;
        for (Ravines.Start start : starts(seed, 12)) {
            Random reference = new Random();
            reference.setSeed(seed + 2);
            long xScale = reference.nextLong();
            long zScale = reference.nextLong();
            int sourceX = start.x() >> 4;
            int sourceZ = start.z() >> 4;
            reference.setSeed(sourceX * xScale ^ sourceZ * zScale ^ (seed + 2));
            assertTrue(reference.nextFloat() <= 0.01F);
            assertEquals(sourceX * 16 + reference.nextInt(16), start.x());
            assertEquals(10 + reference.nextInt(58), start.y());
            assertEquals(sourceZ * 16 + reference.nextInt(16), start.z());
            assertEquals(reference.nextFloat() * (float) (2 * Math.PI), start.heading());
            assertEquals(reference.nextFloat() * 0.25F - 0.125F, start.pitch());
            float thickness = reference.nextFloat() * 4 + reference.nextFloat() * 2;
            assertEquals(thickness, start.thickness());
            assertEquals((int) (112 * (reference.nextFloat() * 0.25F + 0.75F)), start.steps());
            assertEquals(reference.nextLong(), start.tunnelSeed());
        }
    }

    @Test
    void aSourceChunkOutsideTheBandStartsNothing() {
        assertNull(Ravines.start(BiomeFixture.SEED, 0, 0), "chunk 0,0 is not a ravine source on the fixture seed");
        assertNotNull(Ravines.start(BiomeFixture.SEED, BiomeFixture.RAVINE_SOURCE_CHUNK_X, BiomeFixture.RAVINE_SOURCE_CHUNK_Z));
    }

    @Test
    void sectionsStayWithinTheReferenceExtents() {
        double maxWidth = 0;
        double maxHeight = 0;
        for (Ravines.Start start : starts(BiomeFixture.SEED, 12)) {
            assertTrue(start.steps() >= 84 && start.steps() <= 111, "steps " + start.steps());
            final double[] size = {0, 0};
            Ravines.walk(start, start.x() >> 4, start.z() >> 4, (step, x, y, z, halfWidth, halfHeight, pinch) -> {
                size[0] = Math.max(size[0], halfWidth);
                size[1] = Math.max(size[1], halfHeight);
            });
            maxWidth = Math.max(maxWidth, size[0]);
            maxHeight = Math.max(maxHeight, size[1]);
        }
        assertTrue(maxWidth <= 7.5, "half width " + maxWidth);
        assertTrue(maxHeight <= 22.5, "half height " + maxHeight);
        assertTrue(maxWidth > 1.5 && maxHeight > 4.5, "ravines do widen: " + maxWidth + " x " + maxHeight);
    }

    @Test
    void carvingOnlyRemovesTerrainBlocks() {
        long seed = BiomeFixture.SEED;
        int chunkX = BiomeFixture.RAVINE_X >> 4;
        int chunkZ = BiomeFixture.RAVINE_Z >> 4;
        byte[] before = sampleChunk(chunkX, chunkZ);
        byte[] after = before.clone();
        Ravines.carve(seed, chunkX, chunkZ, after);
        int carved = 0;
        for (int index = 0; index < CHUNK; index++) {
            int y = index & 127;
            if (after[index] == before[index]) continue;
            assertEquals(STONE, before[index] & 0xFF, "only stone was removed");
            assertEquals(VanillaBlocks.AIR, after[index] & 0xFF);
            assertTrue(y >= 2 && y <= 120, "carved y " + y);
            carved++;
        }
        assertEquals(VanillaBlocks.AIR, after[BiomeFixture.RAVINE_INDEX], "the recorded ravine centre is carved");
        assertTrue(carved > 100, "carved blocks " + carved);
    }

    @Test
    void waterIceAndBedrockAreNeverReplaced() {
        for (Ravines.Start start : starts(BiomeFixture.SEED, 12)) {
            int chunkX = start.x() >> 4;
            int chunkZ = start.z() >> 4;
            byte[] before = sampleChunk(chunkX, chunkZ);
            byte[] after = before.clone();
            Ravines.carve(BiomeFixture.SEED, chunkX, chunkZ, after);
            for (int index = 0; index < CHUNK; index++) {
                int id = before[index] & 0xFF;
                if (id == VanillaBlocks.WATER || id == VanillaBlocks.ICE || id == VanillaBlocks.BEDROCK) {
                    assertEquals(before[index], after[index], "protected block changed at index " + index);
                }
            }
        }
    }

    /** A chunk of stone with Beta's bedrock floor and a frozen sea in every fourth column. */
    private static byte[] sampleChunk(int chunkX, int chunkZ) {
        Random random = new Random(chunkX * 341873128712L + chunkZ * 132897987541L);
        byte[] blocks = new byte[CHUNK];
        for (int column = 0; column < 256; column++) {
            for (int y = 0; y < 128; y++) {
                int id = STONE;
                if (y <= random.nextInt(5)) id = VanillaBlocks.BEDROCK;
                else if (y <= 63 && (column & 3) == 0) id = y == 63 ? VanillaBlocks.ICE : VanillaBlocks.WATER;
                blocks[column * 128 + y] = (byte) id;
            }
        }
        return blocks;
    }

    private static List<Ravines.Start> starts(long seed, int radius) {
        List<Ravines.Start> starts = new ArrayList<>();
        for (int x = -radius; x < radius; x++) {
            for (int z = -radius; z < radius; z++) {
                Ravines.Start start = Ravines.start(seed, x, z);
                if (start != null) starts.add(start);
            }
        }
        return starts;
    }
}
