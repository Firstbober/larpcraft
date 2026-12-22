package com.firstbober.larpcraft.smoke.biomes;

import com.firstbober.larpcraft.biomes.BiomesFeature;
import com.firstbober.larpcraft.biomes.BiomeFixture;
import com.firstbober.larpcraft.biomes.BiomeKind;
import net.minecraft.block.Block;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * The world each smoke looks at: every recorded column shows the blocks its biome edit leaves, and the
 * recorded ravine centre is open underground. Works on any world of the fixture seed, client or server.
 */
public final class BiomeSiteChecks {
    private static final int DOME_CREST = 66;

    private BiomeSiteChecks() {
    }

    /** Every site's blocks, plus the ravine; empty when all match. */
    public static List<String> failures(World world) {
        List<String> failures = new ArrayList<>();
        for (BiomeFixture.Site site : BiomeFixture.SITES) failures.addAll(siteFailures(world, site));
        failures.addAll(ravineFailures(world));
        return failures;
    }

    public static List<String> siteFailures(World world, BiomeFixture.Site site) {
        BiomeKind kind = site.kind();
        if (kind == null) return vanillaFailures(world, site);
        List<String> failures = new ArrayList<>();
        int x = site.x();
        int z = site.z();
        int seaLevel = world.getBlockId(x, 63, z);
        switch (kind) {
            case OCEAN, FROZEN_OCEAN, RIVER, FROZEN_RIVER -> {
                boolean frozen = kind == BiomeKind.FROZEN_OCEAN || kind == BiomeKind.FROZEN_RIVER;
                int expected = frozen ? Block.ICE.id : Block.WATER.id;
                if (seaLevel != expected) failures.add(site.name() + " has " + name(world, x, 63, z) + " at sea level " + x + ",63," + z);
                if (kind == BiomeKind.RIVER || kind == BiomeKind.FROZEN_RIVER) {
                    if (world.getBlockId(x, 64, z) != 0) failures.add(site.name() + " is not open above sea level at " + x + ",64," + z);
                }
                int floor = topSolid(world, x, z, 62, 40);
                if (floor < 0) failures.add(site.name() + " has no floor under " + x + "," + z);
                else if (world.getBlockId(x, floor, z) != Block.GRAVEL.id) {
                    failures.add(site.name() + " floor at " + x + "," + floor + "," + z + " is " + name(world, x, floor, z) + ", not gravel");
                }
            }
            case SWAMP -> {
                if (world.getBlockId(x, 62, z) != Block.WATER.id) failures.add("the puddle at " + x + ",62," + z + " is " + name(world, x, 62, z));
                if (world.getBlockId(x, 61, z) != Block.DIRT.id || world.getBlockId(x, 60, z) != Block.DIRT.id) {
                    failures.add("the puddle bed at " + x + ",60-61," + z + " is " + name(world, x, 61, z) + "/" + name(world, x, 60, z));
                }
                if (world.getBlockId(x, 63, z) != 0) failures.add("the swamp at " + x + ",63," + z + " is not open: " + name(world, x, 63, z));
            }
            case WINDSWEPT_HILLS -> {
                // Beta's surface routine returns the first free y; its decorator may put an altitude snow
                // layer there even though this feature's windswept biome does not enable weather snow.
                int firstFreeY = world.getTopSolidBlockY(x, z);
                int surfaceY = firstFreeY - 1;
                int above = world.getBlockId(x, firstFreeY, z);
                if (above != 0 && above != Block.SNOW.id) {
                    failures.add("the windswept-hills surface at " + x + "," + firstFreeY + "," + z + " is " + name(world, x, firstFreeY, z));
                }
                for (int y = surfaceY; y >= surfaceY - 2; y--) {
                    if (world.getBlockId(x, y, z) != Block.STONE.id) {
                        failures.add("the stone patch at " + x + "," + y + "," + z + " is " + name(world, x, y, z));
                    }
                }
            }
            case MUSHROOM_FIELDS -> {
                if (world.getBlockId(x, DOME_CREST, z) != BiomesFeature.mycelium.id) {
                    failures.add("the dome crest at " + x + "," + DOME_CREST + "," + z + " is " + name(world, x, DOME_CREST, z));
                }
                for (int y = DOME_CREST - 1; y >= DOME_CREST - 3; y--) {
                    if (world.getBlockId(x, y, z) != Block.DIRT.id) failures.add("dome soil at " + x + "," + y + "," + z + " is " + name(world, x, y, z));
                }
                for (int y = DOME_CREST + 1; y <= 75; y++) {
                    if (world.getBlockId(x, y, z) != 0) failures.add("the dome is not open at " + x + "," + y + "," + z + ": " + name(world, x, y, z));
                }
            }
        }
        return failures;
    }

    /** Beta's own column stands: dry at sea level, no mycelium, with its pristine top block unchanged. */
    private static List<String> vanillaFailures(World world, BiomeFixture.Site site) {
        List<String> failures = new ArrayList<>();
        int x = site.x();
        int z = site.z();
        // Beta returns one above the highest solid block; the fixture records the block's actual y.
        int firstFreeY = world.getTopSolidBlockY(x, z);
        int expectedFirstFreeY = site.top() + 1;
        if (firstFreeY != expectedFirstFreeY) {
            failures.add("the untouched column's first free y at " + x + "," + z + " is " + firstFreeY + ", not " + expectedFirstFreeY);
        }
        if (world.getBlockId(x, 64, z) == BiomesFeature.mycelium.id) failures.add("the untouched column at " + x + ",64," + z + " grew mycelium");
        return failures;
    }

    /** The recorded ravine centre and the air above and below it. */
    public static List<String> ravineFailures(World world) {
        List<String> failures = new ArrayList<>();
        int x = BiomeFixture.RAVINE_X;
        int z = BiomeFixture.RAVINE_Z;
        if (world.getBlockId(x, BiomeFixture.RAVINE_Y, z) != 0) {
            failures.add("the ravine centre " + x + "," + BiomeFixture.RAVINE_Y + "," + z + " is " + name(world, x, BiomeFixture.RAVINE_Y, z));
        }
        int air = 0;
        for (int y = 31; y <= 41; y++) if (world.getBlockId(x, y, z) == 0) air++;
        if (air < 7) failures.add("only " + air + " of 11 blocks are open above the ravine centre " + x + ",31-41," + z);
        return failures;
    }

    /** The top solid block of a column between {@code from} and {@code to}, ignoring water, ice and air. */
    public static int topSolid(World world, int x, int z, int from, int to) {
        for (int y = from; y >= to; y--) {
            int id = world.getBlockId(x, y, z);
            if (id != 0 && id != Block.WATER.id && id != Block.FLOWING_WATER.id && id != Block.ICE.id) return y;
        }
        return -1;
    }

    /** The block at a position, named by the ids the messages use. */
    public static String name(World world, int x, int y, int z) {
        int id = world.getBlockId(x, y, z);
        return id == 0 ? "air" : id == Block.WATER.id ? "water" : id == Block.ICE.id ? "ice" : id == Block.GRAVEL.id ? "gravel"
            : id == Block.DIRT.id ? "dirt" : id == Block.STONE.id ? "stone" : id == Block.GRASS_BLOCK.id ? "grass"
            : id == BiomesFeature.mycelium.id ? "mycelium" : "id " + id;
    }
}
