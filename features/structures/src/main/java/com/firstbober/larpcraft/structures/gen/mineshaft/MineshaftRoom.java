package com.firstbober.larpcraft.structures.gen.mineshaft;

import com.firstbober.larpcraft.structures.gen.BlockKey;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;
import com.firstbober.larpcraft.structures.gen.WorldAccess;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The room every mineshaft starts from: {@code 8 + nextInt(6)} by {@code 5 + nextInt(6)} by {@code 8 + nextInt(6)}
 * at y 50, air up to three blocks above its floor over the whole box, two-deep entrances where children attach
 * and the upper half carved as a half sphere. Entrances are tried along each side at offsets that advance by
 * {@code nextInt(span)} before and 4 after each attempt, stopping three blocks short of the end.
 */
public final class MineshaftRoom extends MineshaftPiece {
    public static final int HEIGHT_SPACE = 4;

    private final List<Box> entrances = new ArrayList<>();

    MineshaftRoom(int depth, Random random, int west, int north) {
        super(new Box(west, Mineshaft.START_Y, north,
            west + 7 + random.nextInt(6), Mineshaft.START_Y + 4 + random.nextInt(6), north + 7 + random.nextInt(6)), null, depth);
    }

    /** The boxes carved open where a child attaches, two deep into the room. */
    public List<Box> entrances() {
        return List.copyOf(entrances);
    }

    @Override
    public String kind() {
        return "room";
    }

    @Override
    public void move(int dx, int dy, int dz) {
        super.move(dx, dy, dz);
        for (Box entrance : entrances) entrance.move(dx, dy, dz);
    }

    @Override
    public void addChildren(MineshaftPiece start, Mineshaft builder, Random random) {
        int depth = this.depth;
        int heightSpace = Math.max(1, box.ySpan() - HEIGHT_SPACE);
        int pos = 0;
        while (pos < box.xSpan()) {
            pos += random.nextInt(box.xSpan());
            if (pos + 3 > box.xSpan()) break;
            MineshaftPiece child = Mineshaft.generateAndAddPiece(start, builder, random,
                box.minX + pos, box.minY + random.nextInt(heightSpace) + 1, box.minZ - 1, Dir.NORTH, depth);
            if (child != null) entrances.add(new Box(child.box.minX, child.box.minY, box.minZ, child.box.maxX, child.box.maxY, box.minZ + 1));
            pos += 4;
        }
        pos = 0;
        while (pos < box.xSpan()) {
            pos += random.nextInt(box.xSpan());
            if (pos + 3 > box.xSpan()) break;
            MineshaftPiece child = Mineshaft.generateAndAddPiece(start, builder, random,
                box.minX + pos, box.minY + random.nextInt(heightSpace) + 1, box.maxZ + 1, Dir.SOUTH, depth);
            if (child != null) entrances.add(new Box(child.box.minX, child.box.minY, box.maxZ - 1, child.box.maxX, child.box.maxY, box.maxZ));
            pos += 4;
        }
        pos = 0;
        while (pos < box.zSpan()) {
            pos += random.nextInt(box.zSpan());
            if (pos + 3 > box.zSpan()) break;
            MineshaftPiece child = Mineshaft.generateAndAddPiece(start, builder, random,
                box.minX - 1, box.minY + random.nextInt(heightSpace) + 1, box.minZ + pos, Dir.WEST, depth);
            if (child != null) entrances.add(new Box(box.minX, child.box.minY, child.box.minZ, box.minX + 1, child.box.maxY, child.box.maxZ));
            pos += 4;
        }
        pos = 0;
        while (pos < box.zSpan()) {
            pos += random.nextInt(box.zSpan());
            if (pos + 3 > box.zSpan()) break;
            MineshaftPiece child = Mineshaft.generateAndAddPiece(start, builder, random,
                box.maxX + 1, box.minY + random.nextInt(heightSpace) + 1, box.minZ + pos, Dir.EAST, depth);
            if (child != null) entrances.add(new Box(box.maxX - 1, child.box.minY, child.box.minZ, box.maxX, child.box.maxY, child.box.maxZ));
            pos += 4;
        }
    }

    @Override
    public void postProcess(WorldAccess world) {
        if (isInInvalidLocation(world)) return;
        generateBox(world, box.minX, box.minY + 1, box.minZ, box.maxX, Math.min(box.minY + 3, box.maxY), box.maxZ,
            BlockKey.AIR, BlockKey.AIR, false);
        for (Box entrance : entrances) {
            generateBox(world, entrance.minX, entrance.maxY - 2, entrance.minZ, entrance.maxX, entrance.maxY, entrance.maxZ,
                BlockKey.AIR, BlockKey.AIR, false);
        }
        generateUpperHalfSphere(world, box.minX, box.minY + 4, box.minZ, box.maxX, box.maxY, box.maxZ, BlockKey.AIR);
    }
}
