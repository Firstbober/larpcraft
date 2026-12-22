package com.firstbober.larpcraft.biomes;

import java.util.Random;

/** Beta-height canyon carver using the 26.4.1 CANYON start stream and cross-section. */
public final class Ravines {
    private static final float PROBABILITY = 0.01F;
    /** Third entry after cave and cave_extra_underground. */
    private static final int CARVER_INDEX = 2;
    private static final int SOURCE_RANGE = 8;
    private static final int MIN_START_Y = 10;
    private static final int MAX_START_Y = 67;
    private static final int LENGTH_SCALE = (4 * 2 - 1) * 16;
    private static final float MAX_PITCH = 0.125F;
    private static final float THICKNESS_RANGE = 6.0F;
    private static final float THICKNESS_PLATEAU = 2.0F;
    private static final int WIDTH_SMOOTHNESS = 3;
    private static final double BASE_RADIUS = 1.5;
    private static final double VERTICAL_SCALE = 3.0;
    private static final int HEIGHT = 128;
    private static final int MAX_CARVE_Y = HEIGHT - 1 - 7;

    private Ravines() {
    }

    /** Source-chunk draws before the independent random walk starts. */
    record Start(int x, int y, int z, float heading, float pitch, float thickness, int steps, long tunnelSeed) {
    }

    static Start start(long seed, int sourceX, int sourceZ) {
        long featureSeed = seed + CARVER_INDEX;
        Random random = new Random(featureSeed);
        return start(random, featureSeed, random.nextLong(), random.nextLong(), sourceX, sourceZ);
    }

    private static Start start(Random random, long featureSeed, long xScale, long zScale, int sourceX, int sourceZ) {
        // WorldgenRandom#setLargeFeatureSeed and LegacyRandomSource use the same 48-bit LCG as Random.
        random.setSeed((sourceX * xScale) ^ (sourceZ * zScale) ^ featureSeed);
        if (random.nextFloat() > PROBABILITY) return null;
        int x = (sourceX << 4) + random.nextInt(16);
        int y = MIN_START_Y + random.nextInt(MAX_START_Y - MIN_START_Y + 1);
        int z = (sourceZ << 4) + random.nextInt(16);
        float heading = random.nextFloat() * (float) (2 * Math.PI);
        float pitch = random.nextFloat() * (2 * MAX_PITCH) - MAX_PITCH;
        // Constant y scale takes no draw. Trapezoid(0, 6, 2) is the sum of U(0, 4) and U(0, 2).
        float shortSide = (THICKNESS_RANGE - THICKNESS_PLATEAU) / 2;
        float thickness = random.nextFloat() * (THICKNESS_RANGE - shortSide) + random.nextFloat() * shortSide;
        int steps = (int) (LENGTH_SCALE * threeQuartersToOne(random));
        return new Start(x, y, z, heading, pitch, thickness, steps, random.nextLong());
    }

    public static void carve(long seed, int chunkX, int chunkZ, byte[] blocks) {
        long featureSeed = seed + CARVER_INDEX;
        Random random = new Random(featureSeed);
        long xScale = random.nextLong();
        long zScale = random.nextLong();
        for (int x = chunkX - SOURCE_RANGE; x <= chunkX + SOURCE_RANGE; x++) {
            for (int z = chunkZ - SOURCE_RANGE; z <= chunkZ + SOURCE_RANGE; z++) {
                Start start = start(random, featureSeed, xScale, zScale, x, z);
                if (start != null) carve(start, chunkX, chunkZ, blocks);
            }
        }
    }

    static void carve(Start start, int chunkX, int chunkZ, byte[] blocks) {
        walk(start, chunkX, chunkZ, (step, x, y, z, width, height, pinch) ->
            carveSection(chunkX << 4, chunkZ << 4, blocks, x, y, z, width, height, pinch));
    }

    @FunctionalInterface
    interface Section {
        void visit(int step, double x, double y, double z, double halfWidth, double halfHeight, float[] pinch);
    }

    static void walk(Start start, int chunkX, int chunkZ, Section section) {
        // The reference's SingleThreadedRandomSource uses the legacy LCG too.
        Random random = new Random(start.tunnelSeed());
        float[] pinch = new float[HEIGHT];
        float widthFactor = 1;
        for (int layer = 0; layer < pinch.length; layer++) {
            if (layer == 0 || random.nextInt(WIDTH_SMOOTHNESS) == 0) {
                widthFactor = 1 + random.nextFloat() * random.nextFloat();
            }
            pinch[layer] = widthFactor * widthFactor;
        }

        double x = start.x(), y = start.y(), z = start.z();
        float heading = start.heading(), pitch = start.pitch();
        float headingDrift = 0, pitchDrift = 0;
        int midX = (chunkX << 4) + 8, midZ = (chunkZ << 4) + 8;
        double reach = start.thickness() + 18.0;
        for (int step = 0; step < start.steps(); step++) {
            double profile = BASE_RADIUS + (float) Math.sin(step * (float) Math.PI / start.steps()) * start.thickness();
            double width = profile * threeQuartersToOne(random);
            double height = profile * VERTICAL_SCALE * threeQuartersToOne(random);

            float horizontal = (float) Math.cos(pitch);
            x += (float) Math.cos(heading) * horizontal;
            y += (float) Math.sin(pitch);
            z += (float) Math.sin(heading) * horizontal;
            pitch = pitch * 0.7F + pitchDrift * 0.05F;
            heading += headingDrift * 0.05F;
            pitchDrift = pitchDrift * 0.8F + jitter(random) * 2.0F;
            headingDrift = headingDrift * 0.5F + jitter(random) * 4.0F;
            if (random.nextInt(4) == 0) continue;

            double dx = x - midX, dz = z - midZ;
            double remaining = start.steps() - step;
            if (dx * dx + dz * dz - remaining * remaining > reach * reach) break;
            if (Math.abs(dx) <= 8 + width && Math.abs(dz) <= 8 + width) {
                section.visit(step, x, y, z, width, height, pinch);
            }
        }
    }

    private static float threeQuartersToOne(Random random) {
        return random.nextFloat() * 0.25F + 0.75F;
    }

    private static float jitter(Random random) {
        return (random.nextFloat() - random.nextFloat()) * random.nextFloat();
    }

    private static void carveSection(int originX, int originZ, byte[] blocks, double x, double y, double z,
                                     double width, double height, float[] pinch) {
        int minX = Math.max(0, (int) Math.ceil(x - width - 0.5) - originX);
        int maxX = Math.min(15, (int) Math.floor(x + width - 0.5) - originX);
        int minZ = Math.max(0, (int) Math.ceil(z - width - 0.5) - originZ);
        int maxZ = Math.min(15, (int) Math.floor(z + width - 0.5) - originZ);
        int minY = Math.max(1, (int) Math.ceil(y - height - 0.5));
        int maxY = Math.min(MAX_CARVE_Y, (int) Math.floor(y + height - 0.5));
        for (int lx = minX; lx <= maxX; lx++) {
            double dx = (originX + lx + 0.5 - x) / width;
            for (int lz = minZ; lz <= maxZ; lz++) {
                double dz = (originZ + lz + 0.5 - z) / width;
                double radial = dx * dx + dz * dz;
                if (radial >= 1.0) continue;
                int base = (lx * 16 + lz) * HEIGHT;
                for (int by = minY; by <= maxY; by++) {
                    double dy = (by + 0.5 - y) / height;
                    if (radial * pinch[by - 1] + dy * dy / 6.0 < 1.0 && replaceable(blocks[base + by])) {
                        blocks[base + by] = VanillaBlocks.AIR;
                    }
                }
            }
        }
    }

    private static boolean replaceable(byte id) {
        return switch (id) {
            case VanillaBlocks.STONE, VanillaBlocks.DIRT, VanillaBlocks.GRASS_BLOCK, VanillaBlocks.SAND,
                 VanillaBlocks.GRAVEL, VanillaBlocks.SANDSTONE -> true;
            default -> false;
        };
    }
}
