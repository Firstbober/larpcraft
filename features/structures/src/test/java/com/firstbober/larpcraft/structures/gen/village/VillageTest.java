package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.Biomes;
import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.Surface;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rule 18 over a flat, all-plains world: the layout is deterministic, never overlaps, keeps its bounds and sizes. */
class VillageTest {
    private static final Surface FLAT = (x, z) -> 64;
    private static final Biomes PLAINS = new Biomes() {
        @Override
        public boolean village(int x, int z) {
            return true;
        }

        @Override
        public boolean villageOnly(int centreX, int centreZ, int half) {
            return true;
        }
    };

    private static Village village(long seed) {
        return village(seed, FLAT, PLAINS);
    }

    private static Village village(long seed, Surface surface, Biomes biomes) {
        Village village = Village.assemble(seed, 0, 0, surface, biomes);
        assert village != null : "no village for seed " + seed;
        return village;
    }

    private static int average(Surface surface, Box footprint) {
        long sum = 0;
        for (int x = footprint.minX; x <= footprint.maxX; x++) {
            for (int z = footprint.minZ; z <= footprint.maxZ; z++) sum += surface.height(x, z);
        }
        return (int) (sum / (long) (footprint.xSpan() * footprint.zSpan()));
    }

    /** Pieces compare by identity, so two layouts are compared through what they place. */
    private static String describe(Village village) {
        StringBuilder out = new StringBuilder();
        for (VillagePiece piece : village.pieces()) {
            out.append(piece.kind()).append(piece.facing).append(piece.box).append('{');
            Plan plan = new Plan(piece.width(), piece.height(), piece.depth());
            piece.plan(plan);
            for (int y = 0; y < plan.height(); y++) {
                for (int z = 0; z < plan.depth(); z++) {
                    for (int x = 0; x < plan.width(); x++) {
                        if (plan.key(x, y, z) != null) out.append(plan.key(x, y, z)).append(':').append(plan.meta(x, y, z)).append(';');
                    }
                }
            }
            out.append(plan.torches().size()).append(',').append(plan.ladders().size()).append(',').append(plan.steps().size()).append('}');
            if (piece.loot() != null) out.append(java.util.Arrays.toString(piece.loot()));
        }
        return out.toString();
    }

    @Test
    void layoutIsDeterministic() {
        assertEquals(describe(village(7)), describe(village(7)));
        assertNotEquals(describe(village(7)), describe(village(8)));
    }

    @Test
    void footprintsNeverOverlapAndStayWithinReach() {
        for (long seed = 0; seed < 40; seed++) {
            List<VillagePiece> pieces = village(seed).pieces();
            assertTrue(pieces.get(0) instanceof Well);
            long nonStreet = pieces.stream().filter(p -> !p.isStreet()).count();
            assertTrue(nonStreet >= Village.MIN_NON_STREET, nonStreet + " non-street pieces");
            for (int i = 0; i < pieces.size(); i++) {
                VillagePiece piece = pieces.get(i);
                int centreX = (piece.box.minX + piece.box.maxX) / 2, centreZ = (piece.box.minZ + piece.box.maxZ) / 2;
                assertTrue(Math.abs(centreX - 5) <= Village.MAX_REACH && Math.abs(centreZ - 5) <= Village.MAX_REACH, piece.toString());
                for (int j = i + 1; j < pieces.size(); j++) {
                    Box other = pieces.get(j).box;
                    assertFalse(piece.box.intersectsXZ(other.minX, other.minZ, other.maxX, other.maxZ), piece + " over " + pieces.get(j));
                }
            }
        }
    }

    @Test
    void piecesHaveTheirSizes() {
        for (VillagePiece piece : village(3).pieces()) {
            assertEquals(piece.box.ySpan(), piece.height());
            if (piece instanceof Street street) {
                assertEquals(3, street.width());
                assertTrue(street.length() >= Street.SEGMENT && street.length() <= 35
                    && street.length() % Street.SEGMENT == 0, street.toString());
            } else if (piece instanceof Well) {
                assertEquals(6, piece.width());
                assertEquals(6, piece.depth());
            } else if (piece.kind().equals("lamp")) {
                assertEquals(3, piece.width());
                assertEquals(2, piece.depth());
                assertEquals(4, piece.height());
            } else {
                Building type = Building.valueOf(piece.kind().toUpperCase(Locale.ROOT));
                assertEquals(type.width, piece.width(), piece.toString());
                assertEquals(type.depth, piece.depth(), piece.toString());
                if (type == Building.SMALL_HOUSE) assertTrue(piece.height() == 6 || piece.height() == 7, piece.toString());
                else assertEquals(type.height(new java.util.Random(0)), piece.height(), piece.toString());
            }
        }
    }

    @Test
    void buildingsStandAtTheirOwnGround() {
        // A cliff along x: the well on the low side, streets reaching the high side.
        Surface cliff = (x, z) -> x < 0 ? 64 : 80;
        boolean low = false, high = false, mixed = false;
        for (long seed = 0; seed < 30; seed++) {
            for (VillagePiece piece : village(seed, cliff, PLAINS).pieces()) {
                int average = average(cliff, piece.box);
                // The well takes its centre column; every other building takes its footprint's average.
                if (!piece.isStreet() && !(piece instanceof Well)) assertEquals(average, piece.ground(), piece.toString());
                low |= average == 64;
                high |= average == 80;
                mixed |= average != 64 && average != 80;
            }
        }
        assertTrue(low && high, "pieces on both sides of the cliff");
        assertTrue(mixed, "a piece straddling the cliff takes the average");
    }

    @Test
    void noVillageWithoutItsBiomeOrEnoughPieces() {
        Biomes tundra = new Biomes() {
            @Override
            public boolean village(int x, int z) {
                return false;
            }

            @Override
            public boolean villageOnly(int centreX, int centreZ, int half) {
                return true;
            }
        };
        assertNull(Village.assemble(1, 0, 0, FLAT, tundra));
        // Only the well's footprint passes the biome test: nothing else fits and the village stays too small.
        Biomes wellOnly = new Biomes() {
            @Override
            public boolean village(int x, int z) {
                return true;
            }

            @Override
            public boolean villageOnly(int centreX, int centreZ, int half) {
                return centreX >= 2 && centreX <= 7 && centreZ >= 2 && centreZ <= 7;
            }
        };
        assertNull(Village.assemble(1, 0, 0, FLAT, wellOnly));
    }

    @Test
    void localCellsMapOntoTheFootprintOnceForEveryFacing() {
        Set<Dir> facings = new HashSet<>();
        for (VillagePiece piece : village(5).pieces()) {
            facings.add(piece.facing);
            Set<Long> cells = new HashSet<>();
            for (int x = 0; x < piece.width(); x++) {
                for (int z = 0; z < piece.depth(); z++) {
                    int worldX = piece.worldX(x, z), worldZ = piece.worldZ(x, z);
                    assertTrue(worldX >= piece.box.minX && worldX <= piece.box.maxX, piece + " x " + worldX);
                    assertTrue(worldZ >= piece.box.minZ && worldZ <= piece.box.maxZ, piece + " z " + worldZ);
                    assertTrue(cells.add(((long) worldX << 32) | worldZ & 0xffffffffL), "two local cells on one world cell");
                }
            }
            assertEquals(piece.box.xSpan() * piece.box.zSpan(), cells.size());
            piece.plan(new Plan(piece.width(), piece.height(), piece.depth()));
        }
        assertEquals(Set.of(Dir.NORTH, Dir.SOUTH, Dir.EAST, Dir.WEST), facings);
    }

    @Test
    void blacksmithForgeBarsUseTheSpecCellsForEveryFacing() {
        for (Dir facing : Dir.values()) {
            Box box = facing == Dir.NORTH || facing == Dir.SOUTH
                ? new Box(0, 0, 0, 9, 5, 6)
                : new Box(0, 0, 0, 6, 5, 9);
            Blacksmith smith = new Blacksmith(0, facing, box, 0, new Random(0));
            Plan plan = new Plan(smith.width(), smith.height(), smith.depth());
            smith.plan(plan);

            Set<Long> cells = new HashSet<>();
            for (int x = 3; x <= 4; x++) {
                assertEquals(BlockKey.IRON_BARS, plan.key(x, 1, 4));
                int worldX = smith.worldX(x, 4), worldY = smith.worldY(1), worldZ = smith.worldZ(x, 4);
                assertTrue(box.contains(worldX, worldY, worldZ));
                assertTrue(cells.add(((long) worldX << 32) | worldZ & 0xffffffffL));
            }
            assertEquals(2, cells.size());
        }
    }
}
