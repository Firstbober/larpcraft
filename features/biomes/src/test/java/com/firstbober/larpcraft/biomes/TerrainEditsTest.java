package com.firstbober.larpcraft.biomes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Acceptance check 3: the terrain edits on synthetic chunk arrays, column by column. */
class TerrainEditsTest {
    private static final long SEED = BiomeFixture.SEED;
    private static final int COLUMN = 128;

    @Test
    void aRiverColumnEndsInWaterAtSeaLevelOverAGravelFloor() {
        BiomeFixture.Site site = BiomeFixture.RIVER;
        byte[] blocks = landColumn(site, 63);
        int base = base(site);
        int[] mycelium = TerrainEdits.apply(chunk(site, blocks), blocks);
        assertEquals(0, mycelium.length);
        int floor = 60 - (int) Math.round(3 * (1 - Math.abs(BiomeMasks.ridge(SEED, site.x(), site.z())) / 0.05));
        assertEquals(58, floor, "the channel floor at the recorded ridge");
        assertEquals(VanillaBlocks.AIR, blocks[base + 64] & 0xFF);
        assertEquals(VanillaBlocks.WATER, blocks[base + 63] & 0xFF, "water at sea level");
        assertEquals(VanillaBlocks.WATER, blocks[base + floor + 1] & 0xFF);
        assertEquals(VanillaBlocks.GRAVEL, blocks[base + floor] & 0xFF, "gravel floor at " + floor);
        assertEquals(VanillaBlocks.STONE, blocks[base + floor - 1] & 0xFF);
    }

    @Test
    void aFrozenRiverFreezesOver() {
        BiomeFixture.Site site = BiomeFixture.FROZEN_RIVER;
        byte[] blocks = landColumn(site, site.top());
        int base = base(site);
        TerrainEdits.apply(chunk(site, blocks), blocks);
        assertEquals(VanillaBlocks.ICE, blocks[base + 63] & 0xFF, "ice at sea level");
        assertEquals(VanillaBlocks.WATER, blocks[base + 62] & 0xFF);
        assertEquals(VanillaBlocks.GRAVEL, blocks[base + 59] & 0xFF);
        assertEquals(VanillaBlocks.AIR, blocks[base + 64] & 0xFF);
        assertEquals(VanillaBlocks.AIR, blocks[base + site.top()] & 0xFF, "the shore above is cut away");
    }

    @Test
    void aDomeColumnEndsInMyceliumOverThreeDirt() {
        BiomeFixture.Site site = BiomeFixture.MUSHROOM_FIELDS;
        byte[] blocks = seaColumn(site, 54);
        int base = base(site);
        int crest = BiomeMasks.domeCrest(SEED, site.x(), site.z());
        assertEquals(66, crest, "the recorded crest");
        int[] placeholders = TerrainEdits.apply(chunk(site, blocks), blocks);
        assertEquals(VanillaBlocks.GRASS_BLOCK, blocks[base + crest] & 0xFF, "the mycelium placeholder at the crest");
        assertEquals(VanillaBlocks.DIRT, blocks[base + crest - 1] & 0xFF);
        assertEquals(VanillaBlocks.DIRT, blocks[base + crest - 2] & 0xFF);
        assertEquals(VanillaBlocks.DIRT, blocks[base + crest - 3] & 0xFF);
        assertEquals(VanillaBlocks.STONE, blocks[base + crest - 4] & 0xFF);
        assertEquals(VanillaBlocks.AIR, blocks[base + crest + 1] & 0xFF);
        assertEquals(VanillaBlocks.AIR, blocks[base + 127] & 0xFF);
        assertEquals(VanillaBlocks.BEDROCK, blocks[base] & 0xFF, "bedrock stays");
        assertTrue(placeholders.length > 0, "the dome reports its placeholders");
        boolean found = false;
        for (int index : placeholders) found |= index == base + crest;
        assertTrue(found, "the crest is reported for the mycelium swap");
    }

    @Test
    void anOceanFloorBecomesGravelUnderTheWater() {
        BiomeFixture.Site site = BiomeFixture.OCEAN;
        byte[] blocks = seaColumn(site, 54);
        int base = base(site);
        int[] mycelium = TerrainEdits.apply(chunk(site, blocks), blocks);
        assertEquals(0, mycelium.length);
        assertEquals(VanillaBlocks.WATER, blocks[base + 63] & 0xFF);
        assertEquals(VanillaBlocks.WATER, blocks[base + 55] & 0xFF);
        assertEquals(VanillaBlocks.GRAVEL, blocks[base + 54] & 0xFF, "the top solid block becomes gravel");
        assertEquals(VanillaBlocks.DIRT, blocks[base + 53] & 0xFF);
        assertEquals(VanillaBlocks.BEDROCK, blocks[base] & 0xFF);
    }

    @Test
    void aFrozenOceanKeepsItsIceOverAGravelFloor() {
        BiomeFixture.Site site = BiomeFixture.FROZEN_OCEAN;
        byte[] blocks = seaColumn(site, 57);
        int base = base(site);
        blocks[base + 63] = VanillaBlocks.ICE;
        TerrainEdits.apply(chunk(site, blocks), blocks);
        assertEquals(VanillaBlocks.ICE, blocks[base + 63] & 0xFF);
        assertEquals(VanillaBlocks.WATER, blocks[base + 62] & 0xFF);
        assertEquals(VanillaBlocks.GRAVEL, blocks[base + 57] & 0xFF);
    }

    @Test
    void aPuddleColumnHoldsWaterOneBlockBelowSeaLevel() {
        BiomeFixture.Site site = BiomeFixture.SWAMP;
        byte[] blocks = landColumn(site, 63);
        int base = base(site);
        TerrainEdits.apply(chunk(site, blocks), blocks);
        assertEquals(VanillaBlocks.AIR, blocks[base + 63] & 0xFF, "above the puddle");
        assertEquals(VanillaBlocks.WATER, blocks[base + 62] & 0xFF, "the puddle");
        assertEquals(VanillaBlocks.DIRT, blocks[base + 61] & 0xFF);
        assertEquals(VanillaBlocks.DIRT, blocks[base + 60] & 0xFF);
        assertEquals(VanillaBlocks.STONE, blocks[base + 59] & 0xFF);
    }

    @Test
    void aHillsStonePatchShowsStone() {
        BiomeFixture.Site site = BiomeFixture.WINDSWEPT_HILLS;
        byte[] blocks = landColumn(site, site.top());
        int base = base(site);
        TerrainEdits.apply(chunk(site, blocks), blocks);
        for (int y = site.top(); y >= site.top() - 2; y--) {
            assertEquals(VanillaBlocks.STONE, blocks[base + y] & 0xFF, "stone at y " + y);
        }
        assertEquals(VanillaBlocks.DIRT, blocks[base + site.top() - 3] & 0xFF, "deeper soil is untouched");
    }

    @Test
    void nothingOutsideTheMasksChanges() {
        BiomeFixture.Site site = BiomeFixture.VANILLA;
        byte[] blocks = new byte[16 * 16 * COLUMN];
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                if (localX == (site.x() & 15) && localZ == (site.z() & 15)) continue;
                fill(blocks, (localX * 16 + localZ) * COLUMN, 70, VanillaBlocks.SAND, VanillaBlocks.SANDSTONE);
            }
        }
        fill(blocks, base(site), site.top(), VanillaBlocks.GRASS_BLOCK, VanillaBlocks.DIRT);
        byte[] before = blocks.clone();
        int[] mycelium = TerrainEdits.apply(chunk(site, blocks, 0.9, 0.1), blocks);
        assertEquals(0, mycelium.length);
        assertArrayEquals(before, blocks);
    }

    /** A chunk holding Beta's terrain for every column but the site's, which is given. */
    private static PristineChunk chunk(BiomeFixture.Site site, byte[] blocks) {
        return chunk(site, blocks, 0.0, 0.0);
    }

    /** The site's column carries its recorded climate; every other column gets {@code elsewhere}. */
    private static PristineChunk chunk(BiomeFixture.Site site, byte[] blocks, double elsewhere, double dryness) {
        double[] temperatures = new double[256];
        double[] downfalls = new double[256];
        temperatures[column(site)] = site.temperature();
        downfalls[column(site)] = site.downfall();
        for (int other = 0; other < 256; other++) {
            if (other == column(site)) continue;
            temperatures[other] = elsewhere;
            downfalls[other] = dryness;
        }
        return new PristineChunk(SEED, site.chunkX(), site.chunkZ(), blocks, temperatures, downfalls);
    }

    /** A land column: grass at {@code top}, three dirt below it, stone to the bedrock floor. */
    private static byte[] landColumn(BiomeFixture.Site site, int top) {
        byte[] blocks = new byte[16 * 16 * COLUMN];
        fill(blocks, base(site), top, VanillaBlocks.GRASS_BLOCK, VanillaBlocks.DIRT);
        return blocks;
    }

    /** A sea column: sand at {@code floor}, three dirt below it, stone to the bedrock floor, water to sea level. */
    private static byte[] seaColumn(BiomeFixture.Site site, int floor) {
        byte[] blocks = new byte[16 * 16 * COLUMN];
        int base = base(site);
        fill(blocks, base, floor, VanillaBlocks.SAND, VanillaBlocks.DIRT);
        for (int y = floor + 1; y <= 63; y++) blocks[base + y] = VanillaBlocks.WATER;
        return blocks;
    }

    private static void fill(byte[] blocks, int base, int top, int surface, int soil) {
        for (int y = 1; y <= top; y++) {
            blocks[base + y] = (byte) (y == top ? surface : y >= top - 3 ? soil : VanillaBlocks.STONE);
        }
        blocks[base] = VanillaBlocks.BEDROCK;
    }

    private static int column(BiomeFixture.Site site) {
        return PristineChunk.column(site.x() & 15, site.z() & 15);
    }

    /** The first block of the site's column in a legacy chunk array. */
    private static int base(BiomeFixture.Site site) {
        return column(site) * COLUMN;
    }
}
