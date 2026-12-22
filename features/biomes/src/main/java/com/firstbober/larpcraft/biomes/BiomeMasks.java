package com.firstbober.larpcraft.biomes;

import net.minecraft.util.math.noise.OctaveSimplexNoiseSampler;

import java.util.Random;

/**
 * The seeded masks that decide where this jar's biomes and terrain edits fall: a slow ridge noise for rivers,
 * a 512-block cell grid for mushroom domes, and two small noises for swamp puddles and the hills' stone
 * patches. Every value is a pure function of the world seed and the column, so chunk borders agree whatever
 * order chunks generate in. 26.4.1 draws these from its noise router and terrain splines; the periods,
 * salts and thresholds here are tuning decisions of the spec and may change after the first in-game look.
 *
 * <p>Every threshold reads a sample in units of one octave of Beta's {@link OctaveSimplexNoiseSampler}: its
 * raw output spans about {@code +/-} {@value #OCTAVE_UNIT} per octave (measured), so a sample divided by
 * that lies in about [-1, 1] and a threshold such as {@code 0.05} means five percent of the noise's range.
 */
public final class BiomeMasks {
    /** River noise: one octave with this seed salt, one ridge per {@link #RIDGE_PERIOD} blocks. */
    public static final long RIDGE_SALT = 427197L;
    /** The base period of 26.4.1's RIDGE noise. */
    public static final double RIDGE_PERIOD = 512.0;
    /** {@code VALLEY_SIZE}: land within this distance of the ridge's zero contour is a river. */
    public static final double RIVER_HALF_WIDTH = 0.05;
    /** Land between the river band and this value slopes down towards the river. */
    public static final double BANK_OUTER = 0.11;

    /** Mushroom domes: one cell of this size has a dome with probability {@link #DOME_CHANCE}. */
    public static final int DOME_CELL = 512;
    /** A dome's centre is at least this far inside its cell, so a dome never crosses a cell border. */
    public static final int DOME_MARGIN = 64;
    public static final int DOME_SPAN = DOME_CELL - 2 * DOME_MARGIN;
    public static final float DOME_CHANCE = 1.0F / 16.0F;
    public static final double DOME_RADIUS = 48.0;
    /** A dome's crest rises this far above sea level at its centre. */
    public static final double DOME_HEIGHT = 5.0;
    public static final int NO_DOME = -1;

    /** Swamp puddle noise: one octave with this seed salt, one puddle per 64 blocks on average. */
    public static final long PUDDLE_SALT = 91537L;
    public static final double PUDDLE_PERIOD = 64.0;

    /** The hills' stone patches: three equal octaves with this seed salt, period 256 blocks. */
    public static final long STONE_SALT = 53721L;
    public static final double STONE_PERIOD = 256.0;
    public static final int STONE_OCTAVES = 3;
    /** A hills column shows stone where its patch noise exceeds this. */
    public static final double STONE_PATCH_THRESHOLD = 0.25;

    /** 26.4.1's BIOME_INFO_NOISE as Beta has it: two octaves with this salt, sampled at 0.0225 like the modifier. */
    public static final long SWAMP_GRASS_SALT = 272921L;
    public static final double SWAMP_GRASS_FREQUENCY = 0.0225;
    public static final double SWAMP_GRASS_THRESHOLD = -0.1;
    public static final int SWAMP_GRASS_DARK = 0x4c763c;
    public static final int SWAMP_GRASS_LIGHT = 0x6a7039;

    /** Measured half-range of one octave of Beta's simplex sampler as {@code OctaveSimplexNoiseSampler} emits it. */
    private static final double OCTAVE_UNIT = 0.55;
    private static final double[] SAMPLE = new double[1];

    private static long seed = Long.MIN_VALUE;
    private static OctaveSimplexNoiseSampler ridge;
    private static OctaveSimplexNoiseSampler puddle;
    private static OctaveSimplexNoiseSampler stone;
    private static OctaveSimplexNoiseSampler swampGrass;
    private static int domeCellX = Integer.MIN_VALUE;
    private static int domeCellZ = Integer.MIN_VALUE;
    private static int domeCentreX;
    private static int domeCentreZ;
    private static boolean domeExists;

    private BiomeMasks() {
    }

    /** The river ridge at a column, about [-1, 1]: rivers follow its zero contour. */
    public static double ridge(long worldSeed, int x, int z) {
        use(worldSeed);
        return unit(ridge, x, z, 1.0 / RIDGE_PERIOD, 0.5, 0.5);
    }

    /** The height a mushroom dome raises this column's crest to, or {@link #NO_DOME} outside every dome. */
    public static int domeCrest(long worldSeed, int x, int z) {
        int cellX = Math.floorDiv(x, DOME_CELL);
        int cellZ = Math.floorDiv(z, DOME_CELL);
        if (cellX != domeCellX || cellZ != domeCellZ) {
            domeCellX = cellX;
            domeCellZ = cellZ;
            Random random = new Random(worldSeed ^ (cellX * 341873128712L + cellZ * 132897987541L));
            domeExists = random.nextFloat() < DOME_CHANCE;
            domeCentreX = cellX * DOME_CELL + DOME_MARGIN + random.nextInt(DOME_SPAN);
            domeCentreZ = cellZ * DOME_CELL + DOME_MARGIN + random.nextInt(DOME_SPAN);
        }
        if (!domeExists) return NO_DOME;
        double distance = Math.hypot(x - domeCentreX, z - domeCentreZ);
        if (distance >= DOME_RADIUS) return NO_DOME;
        double falloff = distance / DOME_RADIUS;
        return VanillaBlocks.SEA_LEVEL + (int) Math.round(DOME_HEIGHT * (1.0 - falloff * falloff));
    }

    /** Whether a swamp column holds a puddle (water one block below sea level) instead of grass. */
    public static boolean puddle(long worldSeed, int x, int z) {
        use(worldSeed);
        return unit(puddle, x, z, 1.0 / PUDDLE_PERIOD, 0.5, 0.5) > 0.0;
    }

    /** Whether a windswept hills column lies in one of the exposed stone patches. */
    public static boolean stonePatch(long worldSeed, int x, int z) {
        use(worldSeed);
        return unit(stone, x, z, 1.0 / STONE_PERIOD, 0.5, 1.0) > STONE_PATCH_THRESHOLD;
    }

    /** 26.4.1's swamp grass colour at a column: darker where the info noise dips below its threshold. */
    public static int swampGrassColor(long worldSeed, int x, int z) {
        use(worldSeed);
        double noise = unit(swampGrass, x, z, SWAMP_GRASS_FREQUENCY, 0.5, 0.5);
        return noise < SWAMP_GRASS_THRESHOLD ? SWAMP_GRASS_DARK : SWAMP_GRASS_LIGHT;
    }

    private static void use(long worldSeed) {
        if (worldSeed == seed) return;
        seed = worldSeed;
        ridge = new OctaveSimplexNoiseSampler(new Random(worldSeed * RIDGE_SALT), 1);
        puddle = new OctaveSimplexNoiseSampler(new Random(worldSeed * PUDDLE_SALT), 1);
        stone = new OctaveSimplexNoiseSampler(new Random(worldSeed * STONE_SALT), STONE_OCTAVES);
        swampGrass = new OctaveSimplexNoiseSampler(new Random(worldSeed * SWAMP_GRASS_SALT), 2);
    }

    /** One sample of {@code sampler} at a block column, in octave units. {@code gain} halves each octave's
     * frequency; {@code amplitude} is the growth of its loudness, 1.0 keeping the octaves equal. */
    private static double unit(OctaveSimplexNoiseSampler sampler, int x, int z, double frequency, double gain,
                               double amplitude) {
        return sampler.sample(SAMPLE, x, z, 1, 1, frequency, frequency, gain, amplitude)[0] / OCTAVE_UNIT;
    }
}
