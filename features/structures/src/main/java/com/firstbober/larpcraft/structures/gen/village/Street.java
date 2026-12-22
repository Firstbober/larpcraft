package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

import java.util.Random;

/**
 * A street, 3 wide, 21, 28 or 35 long, that follows the surface per column. {@code heading} is the direction
 * it extends in from its near end, the side it was attached on. Buildings are tried along both sides after
 * {@code nextInt(5)} blocks and again every {@code 2 + nextInt(5)}, and two streets in three continue at the far
 * end at right angles.
 */
public final class Street extends VillagePiece {
    public static final int MIN_LENGTH = 21;
    public static final int SEGMENT = 7;
    public static final int MIN_FLOOR = 10;

    private final Dir heading;

    Street(int index, Dir heading, Box box, int depth) {
        super(index, heading, box, depth);
        this.heading = heading;
    }

    @Override
    public String kind() {
        return "street";
    }

    @Override
    public boolean isStreet() {
        return true;
    }

    @Override
    public boolean fillsFoundation() {
        return false;
    }

    /** Streets are written per column, not from a plan. */
    @Override
    public void plan(Plan plan) {
    }

    public int length() {
        return depth();
    }

    /**
     * Along each side, from {@code nextInt(5)} and again every {@code 2 + nextInt(5)} blocks, a building is
     * tried; a placed one is skipped by its width. Five failed draws in a row become a lamp post
     * if one fits. Then each far-end side continues two times in three.
     */
    void expand(Village village, Random random) {
        for (boolean right : Village.SIDES) {
            int along = random.nextInt(5);
            int failures = 0;
            while (along < length()) {
                int placed = village.placeBuilding(this, along, right);
                if (placed > 0) {
                    along += placed;
                    failures = 0;
                } else if (++failures == Village.LAMP_AFTER_FAILURES) {
                    village.placeLamp(this, along, right);
                    failures = 0;
                }
                along += 2 + random.nextInt(5);
            }
        }
        for (boolean right : Village.SIDES) village.continueFrom(this, right, random);
    }

    /** The footprint of a building of {@code width} along the street and {@code depth} away from it. */
    Box building(int along, int width, boolean right, int depth) {
        return switch (heading) {
            case NORTH -> {
                int z1 = box.maxZ - along, z0 = z1 - width + 1;
                yield right ? new Box(box.maxX + 1, 0, z0, box.maxX + depth, 0, z1) : new Box(box.minX - depth, 0, z0, box.minX - 1, 0, z1);
            }
            case SOUTH -> {
                int z0 = box.minZ + along, z1 = z0 + width - 1;
                yield right ? new Box(box.minX - depth, 0, z0, box.minX - 1, 0, z1) : new Box(box.maxX + 1, 0, z0, box.maxX + depth, 0, z1);
            }
            case EAST -> {
                int x0 = box.minX + along, x1 = x0 + width - 1;
                yield right ? new Box(x0, 0, box.maxZ + 1, x1, 0, box.maxZ + depth) : new Box(x0, 0, box.minZ - depth, x1, 0, box.minZ - 1);
            }
            default -> {
                int x1 = box.maxX - along, x0 = x1 - width + 1;
                yield right ? new Box(x0, 0, box.minZ - depth, x1, 0, box.minZ - 1) : new Box(x0, 0, box.maxZ + 1, x1, 0, box.maxZ + depth);
            }
        };
    }

    /** A building faces the street it stands beside. */
    Dir facingFor(boolean right) {
        return right ? heading.counterClockwise() : heading.clockwise();
    }

    /** The footprint of a street leaving the far end at a right angle. */
    Box continuation(boolean right, int length) {
        return switch (heading) {
            case NORTH -> right
                ? new Box(box.maxX + 1, 0, box.minZ, box.maxX + length, 0, box.minZ + 2)
                : new Box(box.minX - length, 0, box.minZ, box.minX - 1, 0, box.minZ + 2);
            case SOUTH -> right
                ? new Box(box.minX - length, 0, box.maxZ - 2, box.minX - 1, 0, box.maxZ)
                : new Box(box.maxX + 1, 0, box.maxZ - 2, box.maxX + length, 0, box.maxZ);
            case EAST -> right
                ? new Box(box.maxX - 2, 0, box.maxZ + 1, box.maxX, 0, box.maxZ + length)
                : new Box(box.maxX - 2, 0, box.minZ - length, box.maxX, 0, box.minZ - 1);
            default -> right
                ? new Box(box.minX, 0, box.minZ - length, box.minX + 2, 0, box.minZ - 1)
                : new Box(box.minX, 0, box.maxZ + 1, box.minX + 2, 0, box.maxZ + length);
        };
    }

    Dir continuationHeading(boolean right) {
        return right ? heading.clockwise() : heading.counterClockwise();
    }
}
