package com.firstbober.larpcraft.structures.gen.mineshaft;

import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.Seeds;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Assembles an abandoned mineshaft from its start chunk, with 26.4.1's growth: a room at the chunk corner + 2,
 * y 50, whose branches end at depth 9 or 80 blocks from the room corner; the next piece of a branch is a
 * crossing at {@code nextInt(100) >= 80}, a staircase at {@code >= 70}, otherwise a corridor; a colliding box
 * ends the branch. After the tree is grown it moves down so its top lands uniformly between the tree's height
 * and {@code seaLevel - 10}.
 *
 * <p>Pure: the piece list is a function of the seed and the start chunk only.
 */
public final class Mineshaft {
    public static final int START_Y = 50;
    public static final int MAX_DEPTH = 8;
    public static final int REACH = 80;
    public static final int SEA_LEVEL = 64;
    public static final int SEA_MARGIN = 10;
    /** Salt of the per-piece streams that decide what the chunk stream cannot (the spider spawner's offset). */
    static final long PIECE_SALT = 0x53504944L;

    private final long seed;
    private final int chunkX;
    private final int chunkZ;
    private final List<MineshaftPiece> pieces = new ArrayList<>();

    private Mineshaft(long seed, int chunkX, int chunkZ) {
        this.seed = seed;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    /** The pieces in assembly order. Callers that ask repeatedly go through the owning cache instead. */
    public static List<MineshaftPiece> assemble(long seed, int chunkX, int chunkZ) {
        Mineshaft builder = new Mineshaft(seed, chunkX, chunkZ);
        Random random = Seeds.largeFeature(seed, chunkX, chunkZ);
        random.nextDouble();
        MineshaftRoom room = new MineshaftRoom(0, random, chunkX * 16 + 2, chunkZ * 16 + 2);
        builder.pieces.add(room);
        room.addChildren(room, builder, random);
        builder.moveBelowSeaLevel(random);
        return List.copyOf(builder.pieces);
    }

    boolean collides(Box box) {
        for (MineshaftPiece piece : pieces) {
            if (piece.box.intersects(box)) return true;
        }
        return false;
    }

    void add(MineshaftPiece piece) {
        pieces.add(piece);
    }

    int count() {
        return pieces.size();
    }

    /** {@code StructurePiecesBuilder#moveBelowSeaLevel(seaLevel, minY, random, 10)} with Beta's minimum y 0. */
    private void moveBelowSeaLevel(Random random) {
        Box all = Box.enclosing(pieces);
        int top = all.ySpan() + 1;
        int maxTop = SEA_LEVEL - SEA_MARGIN;
        if (top < maxTop) top += random.nextInt(maxTop - top);
        int dy = top - all.maxY;
        for (MineshaftPiece piece : pieces) piece.move(0, dy, 0);
    }

    /** {@code generateAndAddPiece}: grows one piece at the foot and, when it fits, the branches leaving it. */
    static MineshaftPiece generateAndAddPiece(MineshaftPiece start, Mineshaft builder, Random random,
                                              int footX, int footY, int footZ, Dir facing, int depth) {
        if (depth > MAX_DEPTH) return null;
        if (Math.abs(footX - start.box.minX) <= REACH && Math.abs(footZ - start.box.minZ) <= REACH) {
            MineshaftPiece piece = createRandomShaftPiece(builder, random, footX, footY, footZ, facing, depth + 1);
            if (piece != null) {
                builder.add(piece);
                piece.addChildren(start, builder, random);
            }
            return piece;
        }
        return null;
    }

    private static MineshaftPiece createRandomShaftPiece(Mineshaft builder, Random random,
                                                         int footX, int footY, int footZ, Dir facing, int depth) {
        int selection = random.nextInt(100);
        if (selection >= 80) {
            Box box = MineshaftCrossing.findCrossing(builder, random, footX, footY, footZ, facing);
            if (box != null) return new MineshaftCrossing(depth, box, facing);
        } else if (selection >= 70) {
            Box box = MineshaftStairs.findStairs(builder, footX, footY, footZ, facing);
            if (box != null) return new MineshaftStairs(depth, box, facing);
        } else {
            Box box = MineshaftCorridor.findCorridorSize(builder, random, footX, footY, footZ, facing);
            if (box != null) {
                Random pieceRandom = Seeds.pieceRandom(builder.seed, PIECE_SALT, builder.chunkX, builder.chunkZ, builder.count());
                return new MineshaftCorridor(depth, random, box, facing, pieceRandom);
            }
        }
        return null;
    }
}
