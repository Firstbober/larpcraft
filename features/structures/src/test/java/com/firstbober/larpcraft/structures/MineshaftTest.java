package com.firstbober.larpcraft.structures;

import com.firstbober.larpcraft.structures.gen.AssemblyCache;
import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Placement;
import com.firstbober.larpcraft.structures.gen.mineshaft.Mineshaft;
import com.firstbober.larpcraft.structures.gen.mineshaft.MineshaftCorridor;
import com.firstbober.larpcraft.structures.gen.mineshaft.MineshaftPiece;
import com.firstbober.larpcraft.structures.gen.mineshaft.MineshaftRoom;
import com.firstbober.larpcraft.structures.gen.WorldAccess;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fixture mineshaft, the reach and depth bounds of its branches, and determinism through the cache. */
class MineshaftTest {
    private static final AssemblyCache.Key FIXTURE = new AssemblyCache.Key(StructureFixture.SEED, false,
        StructureFixture.MINESHAFT_CHUNK_X, StructureFixture.MINESHAFT_CHUNK_Z);
    private static final AssemblyCache.Key OTHER = new AssemblyCache.Key(StructureFixture.SEED, false, 12, -13);

    private static Supplier<Optional<List<MineshaftPiece>>> loader() {
        return () -> Optional.of(Mineshaft.assemble(StructureFixture.SEED, StructureFixture.MINESHAFT_CHUNK_X, StructureFixture.MINESHAFT_CHUNK_Z));
    }

    @Test
    void seedZeroGrowsTheFixtureTree() {
        List<MineshaftPiece> pieces = loader().get().orElseThrow();
        assertEquals(StructureFixture.MINESHAFT_PIECES, pieces.size());
        MineshaftRoom room = assertInstanceOf(MineshaftRoom.class, pieces.get(0));
        assertEquals(StructureFixture.MINESHAFT_ROOM_AT_START, room.box.copy().move(0, -StructureFixture.MINESHAFT_SHIFT, 0));
        Map<String, Integer> kinds = new TreeMap<>();
        for (MineshaftPiece piece : pieces) kinds.merge(piece.kind(), 1, Integer::sum);
        assertEquals(Map.of("room", 1, "corridor", 110, "crossing", 34, "stairs", 3), kinds);
        long cobwebCorridors = pieces.stream().filter(p -> p instanceof MineshaftCorridor corridor && corridor.spiderCorridor).count();
        assertEquals(2, cobwebCorridors);
    }

    @Test
    void branchesStayWithinReachAndDepth() {
        long seed = 1;
        int examined = 0;
        for (int chunkX = -32; chunkX <= 32 && examined < 3; chunkX++) {
            for (int chunkZ = -32; chunkZ <= 32 && examined < 3; chunkZ++) {
                if (!Placement.isMineshaftChunk(seed, chunkX, chunkZ)) continue;
                examined++;
                List<MineshaftPiece> pieces = Mineshaft.assemble(seed, chunkX, chunkZ);
                Box room = pieces.get(0).box;
                for (MineshaftPiece piece : pieces) {
                    assertTrue(piece.depth <= Mineshaft.MAX_DEPTH + 1, piece.toString());
                    assertTrue(piece.box.maxX >= room.minX - Mineshaft.REACH && piece.box.minX <= room.minX + Mineshaft.REACH, piece.toString());
                    assertTrue(piece.box.maxZ >= room.minZ - Mineshaft.REACH && piece.box.minZ <= room.minZ + Mineshaft.REACH, piece.toString());
                }
                // After the move, the tree's top lands between its height and sea level minus the margin.
                Box all = Box.enclosing(pieces);
                assertTrue(all.maxY >= all.ySpan() && all.maxY <= Mineshaft.SEA_LEVEL - Mineshaft.SEA_MARGIN, all.toString());
                assertTrue(all.minY >= 0, all.toString());
            }
        }
        assertEquals(3, examined);
    }

    /** Pieces compare by identity, so the lists are compared as the kind, depth and box of every piece. */
    private static String describe(List<MineshaftPiece> pieces) {
        return pieces.toString();
    }

    @Test
    void assemblingTwiceIsTheSame() {
        assertEquals(describe(loader().get().orElseThrow()),
            describe(Mineshaft.assemble(StructureFixture.SEED, StructureFixture.MINESHAFT_CHUNK_X, StructureFixture.MINESHAFT_CHUNK_Z)));
        assertNotEquals(describe(loader().get().orElseThrow()), describe(Mineshaft.assemble(StructureFixture.SEED, 12, -13)));
    }

    @Test
    void askingForDifferentChunksFirstGivesTheSameAssembly() {
        AssemblyCache<List<MineshaftPiece>> fixtureFirst = new AssemblyCache<>(32);
        AssemblyCache<List<MineshaftPiece>> otherFirst = new AssemblyCache<>(32);
        String expected = describe(fixtureFirst.get(FIXTURE, loader()).orElseThrow());
        String other = describe(otherFirst.get(OTHER, () -> Optional.of(Mineshaft.assemble(StructureFixture.SEED, 12, -13))).orElseThrow());
        assertEquals(expected, describe(otherFirst.get(FIXTURE, loader()).orElseThrow()));
        assertEquals(other, describe(fixtureFirst.get(OTHER, () -> Optional.of(Mineshaft.assemble(StructureFixture.SEED, 12, -13))).orElseThrow()));
        assertNotEquals(expected, other);
    }

    @Test
    void fixtureDrawsProduceEqualPerCellWritesAfterDifferentRequestOrders() {
        AssemblyCache<List<MineshaftPiece>> fixtureFirst = new AssemblyCache<>(32);
        AssemblyCache<List<MineshaftPiece>> otherFirst = new AssemblyCache<>(32);
        List<MineshaftPiece> first = fixtureFirst.get(FIXTURE, loader()).orElseThrow();
        otherFirst.get(OTHER, () -> Optional.of(Mineshaft.assemble(StructureFixture.SEED, 12, -13)));
        List<MineshaftPiece> second = otherFirst.get(FIXTURE, loader()).orElseThrow();

        assertEquals(describe(first), describe(second));
        assertEquals(perCellWrites(first), perCellWrites(second));
    }

    /** Records each final block and block-entity draw at its world cell in a deterministic seed-only test world. */
    private static Map<String, String> perCellWrites(List<MineshaftPiece> pieces) {
        Box bounds = Box.enclosing(pieces);
        Map<String, String> chunks = new TreeMap<>();
        for (int chunkX = bounds.minX >> 4; chunkX <= bounds.maxX >> 4; chunkX++) {
            for (int chunkZ = bounds.minZ >> 4; chunkZ <= bounds.maxZ >> 4; chunkZ++) {
                TraceWorld world = new TraceWorld(chunkX, chunkZ);
                for (MineshaftPiece piece : pieces) {
                    if (piece.touches(chunkX, chunkZ)) piece.postProcess(world);
                }
                chunks.put(chunkX + "," + chunkZ, world.trace());
            }
        }
        return chunks;
    }

    private static final class TraceWorld implements WorldAccess {
        private static final int TERRAIN = 100;
        private final int minX;
        private final int minZ;
        private final Map<String, Integer> blocks = new HashMap<>();
        private final Map<String, String> writes = new TreeMap<>();

        TraceWorld(int chunkX, int chunkZ) {
            minX = chunkX * 16;
            minZ = chunkZ * 16;
        }

        @Override
        public boolean inChunk(int x, int y, int z) {
            return x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16 && y >= MIN_Y && y <= MAX_Y;
        }

        @Override
        public int chunkMinX() { return minX; }

        @Override
        public int chunkMinZ() { return minZ; }

        @Override
        public int block(int x, int y, int z) {
            if (!inChunk(x, y, z)) return 0;
            return blocks.getOrDefault(cell(x, y, z), y < 60 ? TERRAIN : 0);
        }

        @Override
        public void set(int x, int y, int z, int id, int meta) {
            if (!inChunk(x, y, z)) return;
            String cell = cell(x, y, z);
            blocks.put(cell, id);
            writes.put(cell, "block:" + id + ":" + meta);
        }

        @Override
        public boolean sturdy(int x, int y, int z) {
            int id = block(x, y, z);
            return inChunk(x, y, z) && id != 0 && id != id(BlockKey.COBWEB);
        }

        @Override
        public boolean canHangFrom(int x, int y, int z) {
            return sturdy(x, y, z) && block(x, y, z) != id(BlockKey.GRAVEL);
        }

        @Override
        public boolean liquid(int x, int y, int z) { return false; }

        @Override
        public int surface(int x, int z) { return 64; }

        @Override
        public int id(BlockKey key) {
            return key == BlockKey.AIR ? 0 : key.ordinal() + 1;
        }

        @Override
        public void chestMinecart(int x, int y, int z, long lootSeed) {
            writes.put(cell(x, y, z), "cart:" + lootSeed);
        }

        @Override
        public void spawner(int x, int y, int z, String entityId) {
            String cell = cell(x, y, z);
            blocks.put(cell, id(BlockKey.SPAWNER));
            writes.put(cell, "spawner:" + entityId);
        }

        @Override
        public void chest(int x, int y, int z, com.firstbober.larpcraft.structures.gen.LootStack[] slots) {
            String cell = cell(x, y, z);
            blocks.put(cell, id(BlockKey.CHEST));
            writes.put(cell, "chest");
        }

        private String trace() {
            return writes.toString();
        }

        private static String cell(int x, int y, int z) {
            return x + "," + y + "," + z;
        }
    }

    @Test
    void aSmallCacheRebuildsWhatItEvicted() {
        AssemblyCache<List<MineshaftPiece>> cache = new AssemblyCache<>(1);
        String expected = describe(cache.get(FIXTURE, loader()).orElseThrow());
        cache.get(OTHER, () -> Optional.of(Mineshaft.assemble(StructureFixture.SEED, 12, -13)));
        assertFalse(cache.contains(FIXTURE));
        assertEquals(expected, describe(cache.get(FIXTURE, loader()).orElseThrow()));
        assertEquals(1, cache.size());
    }
}
