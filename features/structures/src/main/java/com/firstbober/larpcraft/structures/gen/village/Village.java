package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.Biomes;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.Seeds;
import com.firstbober.larpcraft.structures.gen.Surface;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lays a village out from its start chunk, as Beta 1.8's {@code MapGenVillage.Start} does: a well at the chunk
 * corner + 2 with a random facing and a street on each side; streets are processed in random order, buildings
 * drawn along both sides under per-village limits, lamp posts after five failed draws in a row, and two
 * streets in three continue at the far end at right angles. A building is rejected beyond 112 blocks from the
 * well in x or z, deeper than 50, over another piece's footprint, or where a square of half-size
 * {@code max(x, z) / 2 + 4} around its centre holds a non-village biome. A village with two or fewer
 * non-street pieces is not generated.
 *
 * <p>Pure given the surface preview and the biome tests: the piece list is a function of the seed and the
 * start chunk. Each building stands at the integer average surface over its own footprint.
 */
public final class Village {
    public static final int MAX_REACH = 112;
    public static final int MAX_DEPTH = 50;
    /** Valid with at least three non-street pieces. */
    public static final int MIN_NON_STREET = 3;
    public static final int LAMP_AFTER_FAILURES = 5;
    public static final int BIOME_MARGIN = 4;
    private static final Building[] BUILDINGS = Building.values();
    static final boolean[] SIDES = {true, false};
    private static final Dir[] WELL_SIDES = {Dir.NORTH, Dir.SOUTH, Dir.WEST, Dir.EAST};

    private final Random random;
    private final Surface surface;
    private final Biomes biomes;
    private final int startChunkX;
    private final int startChunkZ;
    private final int wellCentreX;
    private final int wellCentreZ;
    private List<VillagePiece> pieces = new ArrayList<>();
    private final List<Street> pendingStreets = new ArrayList<>();
    private final int[] remaining = new int[BUILDINGS.length];
    private int nonStreet;

    private Village(long seed, int chunkX, int chunkZ, Surface surface, Biomes biomes) {
        random = Seeds.largeFeature(seed, chunkX, chunkZ);
        this.surface = surface;
        this.biomes = biomes;
        startChunkX = chunkX;
        startChunkZ = chunkZ;
        wellCentreX = chunkX * 16 + 5;
        wellCentreZ = chunkZ * 16 + 5;
    }

    /** The village starting in the chunk, or {@code null} when its biome is no village biome or it stays too small. */
    public static Village assemble(long seed, int chunkX, int chunkZ, Surface surface, Biomes biomes) {
        return new Village(seed, chunkX, chunkZ, surface, biomes).grow();
    }

    public int startChunkX() {
        return startChunkX;
    }

    public int startChunkZ() {
        return startChunkZ;
    }

    public int wellCentreX() {
        return wellCentreX;
    }

    public int wellCentreZ() {
        return wellCentreZ;
    }

    public Well well() {
        return (Well) pieces.get(0);
    }

    /** The pieces in assembly order: the well first, a street before the buildings along it. */
    public List<VillagePiece> pieces() {
        return pieces;
    }

    private Village grow() {
        if (!biomes.village(wellCentreX, wellCentreZ)) return null;
        for (Building type : BUILDINGS) {
            remaining[type.ordinal()] = type.min + random.nextInt(type.max - type.min + 1);
        }
        Dir facing = Dir.by2D(random.nextInt(4));
        int ground = surface.height(wellCentreX, wellCentreZ);
        int x = startChunkX * 16 + 2, z = startChunkZ * 16 + 2;
        Well well = new Well(0, facing, new Box(x, ground - Well.BELOW_GROUND, z, x + 5, ground + 3, z + 5), 0);
        add(well);
        for (Dir side : WELL_SIDES) {
            Dir heading = well.toWorld(side);
            addStreet(newStreet(pieces.size(), heading, firstStreet(heading, well, streetLength()), 0));
        }
        while (!pendingStreets.isEmpty()) {
            pendingStreets.remove(random.nextInt(pendingStreets.size())).expand(this, random);
        }
        if (nonStreet < MIN_NON_STREET) return null;
        pieces = List.copyOf(pieces);
        return this;
    }

    private void add(VillagePiece piece) {
        pieces.add(piece);
        if (piece instanceof Street street) pendingStreets.add(street);
        else nonStreet++;
    }

    /** Streets are 21, 28 or 35 long. */
    private int streetLength() {
        return Street.MIN_LENGTH + Street.SEGMENT * random.nextInt(3);
    }

    /** The first street of a side: 3 wide beside the well's middle, running away from it. */
    private Box firstStreet(Dir heading, Well well, int length) {
        Box b = well.box;
        return switch (heading) {
            case NORTH -> new Box(b.minX + 1, 0, b.minZ - length, b.minX + 3, 0, b.minZ - 1);
            case SOUTH -> new Box(b.minX + 1, 0, b.maxZ + 1, b.minX + 3, 0, b.maxZ + length);
            case WEST -> new Box(b.minX - length, 0, b.minZ + 1, b.minX - 1, 0, b.minZ + 3);
            default -> new Box(b.maxX + 1, 0, b.minZ + 1, b.maxX + length, 0, b.minZ + 3);
        };
    }

    /**
     * Grounds a street at the average surface over its footprint. A street beyond the reach, whose floor is
     * below y 10, or that runs over another piece is rejected.
     */
    private Street newStreet(int index, Dir heading, Box footprint, int depth) {
        if (!withinReach(footprint) || collides(footprint)) return null;
        int ground = ground(footprint);
        if (ground - 1 < Street.MIN_FLOOR) return null;
        return new Street(index, heading, new Box(footprint.minX, ground - 1, footprint.minZ, footprint.maxX, ground + 1, footprint.maxZ), depth);
    }

    private void addStreet(Street street) {
        if (street != null) add(street);
    }

    /** Tries the full length, then shorter by a segment, until the street fits; {@code null} when none does. */
    private Street continuation(Street from, boolean right, int length) {
        for (; length >= Street.SEGMENT; length -= Street.SEGMENT) {
            Street street = newStreet(pieces.size(), from.continuationHeading(right), from.continuation(right, length), from.depth);
            if (street != null) return street;
        }
        return null;
    }

    /** Two streets in three continue at each far-end side, at a right angle. */
    void continueFrom(Street from, boolean right, Random random) {
        if (random.nextInt(3) != 0) addStreet(continuation(from, right, streetLength()));
    }

    /** The integer average surface over a footprint. */
    private int ground(Box footprint) {
        long sum = 0;
        for (int x = footprint.minX; x <= footprint.maxX; x++) {
            for (int z = footprint.minZ; z <= footprint.maxZ; z++) sum += surface.height(x, z);
        }
        return (int) (sum / (long) (footprint.xSpan() * footprint.zSpan()));
    }

    /** Footprints never overlap: every piece stands at its own height, so only x and z are compared. */
    private boolean collides(Box footprint) {
        for (VillagePiece piece : pieces) {
            if (piece.box.intersectsXZ(footprint.minX, footprint.minZ, footprint.maxX, footprint.maxZ)) return true;
        }
        return false;
    }

    /** Keeps the footprint within the reach used by the chunk's candidate search. */
    private boolean withinReach(Box footprint) {
        return footprint.minX >= wellCentreX - MAX_REACH && footprint.maxX <= wellCentreX + MAX_REACH
            && footprint.minZ >= wellCentreZ - MAX_REACH && footprint.maxZ <= wellCentreZ + MAX_REACH;
    }

    /** The reach, depth and biome tests every building passes before it is grounded. */
    private boolean accepts(Box footprint, int depth) {
        if (!withinReach(footprint) || depth > MAX_DEPTH || collides(footprint)) return false;
        int centreX = footprint.minX + (footprint.xSpan() - 1) / 2;
        int centreZ = footprint.minZ + (footprint.zSpan() - 1) / 2;
        return biomes.villageOnly(centreX, centreZ, Math.max(footprint.xSpan(), footprint.zSpan()) / 2 + BIOME_MARGIN);
    }

    /** Draws a building and, when it passes the tests, grounds it; returns its width along the street, or 0. */
    int placeBuilding(Street street, int along, boolean right) {
        Building type = draw();
        if (type == null) return 0;
        Box footprint = street.building(along, type.width, right, type.depth);
        if (!accepts(footprint, street.depth + 1)) return 0;
        int ground = ground(footprint);
        Box box = new Box(footprint.minX, ground - 1, footprint.minZ, footprint.maxX, ground - 2 + type.height(random), footprint.maxZ);
        add(type.create(pieces.size(), street.facingFor(right), box, street.depth + 1, random));
        remaining[type.ordinal()]--;
        return type.width;
    }

    /** Grounds a lamp post at a position along a street when it fits. */
    void placeLamp(Street street, int along, boolean right) {
        Box footprint = street.building(along, LampPost.WIDTH, right, LampPost.DEPTH);
        if (!accepts(footprint, street.depth + 1)) return;
        int ground = ground(footprint);
        add(new LampPost(pieces.size(), street.facingFor(right),
            new Box(footprint.minX, ground - 1, footprint.minZ, footprint.maxX, ground + 2, footprint.maxZ), street.depth + 1));
    }

    /** Draws from the original weights, excluding pieces that already reached their per-village cap. */
    private Building draw() {
        int total = 0;
        for (Building type : BUILDINGS) {
            if (remaining[type.ordinal()] > 0) total += type.weight;
        }
        if (total == 0) return null;
        int roll = random.nextInt(total);
        for (Building type : BUILDINGS) {
            if (remaining[type.ordinal()] > 0 && (roll -= type.weight) < 0) return type;
        }
        throw new IllegalStateException("no building for roll");
    }
}
