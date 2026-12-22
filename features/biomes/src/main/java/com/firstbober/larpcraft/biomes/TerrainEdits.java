package com.firstbober.larpcraft.biomes;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * The terrain edits this jar makes in every new chunk, at the terrain stage of
 * {@code OverworldChunkGenerator#getChunk} once Beta's surfaces stand and before its caves are carved:
 * river channels and banks, mushroom domes, gravel floors under water, swamp puddles and the hills' stone
 * patches. Every mask is a function of the seed and the column, so chunk borders agree whatever the order
 * chunks generate in; chunks that already exist never pass this way again.
 *
 * <p>Only vanilla ids travel through a chunk's legacy {@code byte[]}, so a dome writes grass where its
 * mycelium belongs and returns those indices; the chunk swaps them once StationAPI has flattened it.
 */
public final class TerrainEdits {
    /** A river's floor: the channel bottom at its centre, three blocks deeper than at its edge. */
    public static final int RIVER_FLOOR_MAX = 60;
    public static final int RIVER_FLOOR_DEPTH = 3;
    /** A swamp puddle's water surface, one block below Beta's sea level. */
    public static final int PUDDLE_LEVEL = VanillaBlocks.SEA_LEVEL - 1;
    /** The dome's surface layer: mycelium over three dirt, stone below. */
    private static final int DOME_SOIL_DEPTH = 3;
    private static final int HILLS_STONE_DEPTH = 2;
    private static final int[] NONE = new int[0];

    private TerrainEdits() {
    }

    /** Edits a chunk of the given world; see {@link #apply(PristineChunk, byte[])}. */
    public static int[] apply(World world, int chunkX, int chunkZ, byte[] blocks) {
        return apply(PristineTerrain.chunk(world, chunkX, chunkZ), blocks);
    }

    /**
     * Edits the chunk Beta generated in {@code blocks}, which must be the pristine terrain of {@code chunk}.
     *
     * @return the block indices ({@code (localX * 16 + localZ) * 128 + y}) that hold a mycelium placeholder
     */
    public static int[] apply(PristineChunk chunk, byte[] blocks) {
        int[] placeholders = NONE;
        long seed = chunk.seed;
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int column = PristineChunk.column(localX, localZ);
                int base = column * 128;
                int x = chunk.chunkX * 16 + localX;
                int z = chunk.chunkZ * 16 + localZ;
                int top = chunk.top[column];
                boolean sea = chunk.sea[column];
                BiomeKind kind = chunk.kind(localX, localZ);
                boolean water = kind == BiomeKind.OCEAN || kind == BiomeKind.FROZEN_OCEAN
                    || kind == BiomeKind.RIVER || kind == BiomeKind.FROZEN_RIVER;
                int crest = BiomeMasks.domeCrest(seed, x, z);
                boolean domed = crest != BiomeMasks.NO_DOME;
                double ridge = Math.abs(BiomeMasks.ridge(seed, x, z));

                if (domed) raiseDome(blocks, base, crest);
                if (kind == BiomeKind.RIVER || kind == BiomeKind.FROZEN_RIVER) {
                    digRiver(blocks, base, ridge, chunk.temperature[column] < BiomeOverlay.ICE_TEMPERATURE);
                } else if (!domed && !sea && top > VanillaBlocks.SEA_LEVEL
                    && ridge >= BiomeMasks.RIVER_HALF_WIDTH && ridge < BiomeMasks.BANK_OUTER) {
                    cutBank(blocks, base, top, ridge);
                }
                if (water) gravelFloor(blocks, base);
                if (kind == BiomeKind.SWAMP && top <= VanillaBlocks.SEA_LEVEL + 1) {
                    levelPuddle(blocks, base, top, BiomeMasks.puddle(seed, x, z));
                }
                if (kind == BiomeKind.WINDSWEPT_HILLS && BiomeMasks.stonePatch(seed, x, z)) {
                    exposeStone(blocks, base, top);
                }
                if (crest > VanillaBlocks.SEA_LEVEL) placeholders = append(placeholders, base + crest);
            }
        }
        return placeholders;
    }

    /** Swaps every grass placeholder a cave or ravine left alone for mycelium, now that the chunk holds states. */
    public static void installMycelium(Chunk chunk, int[] placeholders, int myceliumId) {
        for (int index : placeholders) {
            int localX = index >> 11;
            int localZ = index >> 7 & 15;
            int y = index & 127;
            if (chunk.getBlockId(localX, y, localZ) == VanillaBlocks.GRASS_BLOCK) {
                chunk.setBlock(localX, y, localZ, myceliumId);
            }
        }
    }

    /** Fills the column up to the dome's crest; where the crest stays under water only stone is added. */
    private static void raiseDome(byte[] blocks, int base, int crest) {
        boolean dry = crest > VanillaBlocks.SEA_LEVEL;
        for (int y = 1; y <= crest; y++) {
            int id = blocks[base + y] & 0xFF;
            if (id == VanillaBlocks.BEDROCK || (!dry && VanillaBlocks.isSolid(id))) continue;
            blocks[base + y] = (byte) (!dry || y <= crest - DOME_SOIL_DEPTH - 1 ? VanillaBlocks.STONE
                : y == crest ? VanillaBlocks.GRASS_BLOCK : VanillaBlocks.DIRT);
        }
        if (dry) {
            for (int y = crest + 1; y < 128; y++) blocks[base + y] = 0;
        }
    }

    /** Cuts the channel down to its floor and fills it to sea level, frozen over where Beta's rule freezes. */
    private static void digRiver(byte[] blocks, int base, double ridge, boolean frozen) {
        int floor = RIVER_FLOOR_MAX - (int) Math.round(RIVER_FLOOR_DEPTH * (1.0 - ridge / BiomeMasks.RIVER_HALF_WIDTH));
        for (int y = floor + 1; y <= VanillaBlocks.SEA_LEVEL; y++) {
            blocks[base + y] = (byte) (frozen && y == VanillaBlocks.SEA_LEVEL ? VanillaBlocks.ICE : VanillaBlocks.WATER);
        }
        for (int y = VanillaBlocks.SEA_LEVEL + 1; y < 128; y++) blocks[base + y] = 0;
    }

    /** Slopes a bank down towards the river: the further from the channel, the less is cut. */
    private static void cutBank(byte[] blocks, int base, int top, double ridge) {
        double slope = (ridge - BiomeMasks.RIVER_HALF_WIDTH) / (BiomeMasks.BANK_OUTER - BiomeMasks.RIVER_HALF_WIDTH);
        int cut = VanillaBlocks.SEA_LEVEL + (int) Math.round((top - VanillaBlocks.SEA_LEVEL) * slope);
        for (int y = cut + 1; y <= top; y++) blocks[base + y] = 0;
    }

    /** 26.4.1's underwater floor: the top solid block of the column becomes gravel. */
    private static void gravelFloor(byte[] blocks, int base) {
        for (int y = VanillaBlocks.SEA_LEVEL - 1; y >= 1; y--) {
            int id = blocks[base + y] & 0xFF;
            if (!VanillaBlocks.isSolid(id)) continue;
            if (id != VanillaBlocks.BEDROCK) blocks[base + y] = VanillaBlocks.GRAVEL;
            return;
        }
    }

    /** Sets the column to grass at sea level, or to a puddle of water one block lower; dirt below either. */
    private static void levelPuddle(byte[] blocks, int base, int top, boolean wet) {
        int level = wet ? PUDDLE_LEVEL : VanillaBlocks.SEA_LEVEL;
        for (int y = level + 1; y < 128; y++) blocks[base + y] = 0;
        blocks[base + level] = (byte) (wet ? VanillaBlocks.WATER : VanillaBlocks.GRASS_BLOCK);
        blocks[base + level - 1] = VanillaBlocks.DIRT;
        blocks[base + level - 2] = VanillaBlocks.DIRT;
        for (int y = 1; y < level - 2; y++) {
            if (y > top && blocks[base + y] == 0) blocks[base + y] = VanillaBlocks.DIRT;
        }
    }

    private static void exposeStone(byte[] blocks, int base, int top) {
        for (int y = top; y >= top - HILLS_STONE_DEPTH && y >= 1; y--) {
            int id = blocks[base + y] & 0xFF;
            if (id == VanillaBlocks.GRASS_BLOCK || id == VanillaBlocks.DIRT) blocks[base + y] = VanillaBlocks.STONE;
        }
    }

    private static int[] append(int[] indices, int index) {
        if (indices == NONE) return new int[]{index};
        int[] grown = new int[indices.length + 1];
        System.arraycopy(indices, 0, grown, 0, indices.length);
        grown[indices.length] = index;
        return grown;
    }
}
