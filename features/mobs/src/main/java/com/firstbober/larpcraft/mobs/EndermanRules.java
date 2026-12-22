package com.firstbober.larpcraft.mobs;

import net.minecraft.block.Block;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/**
 * Pure 26.4.1 rules of the enderman: the stare cone, the anger duration and the random-teleport landing test
 * of {@code LivingEntity#randomTeleport} plus {@code Enderman#canRandomlyTeleportTo}, reduced to block ids so
 * the landing search can be checked without a world.
 */
public final class EndermanRules {
    /** A stare is the view direction meeting the eyes within a cone of {@code dot > 1 - 0.025 / distance}. */
    public static final double STARE_CONE = 0.025;
    /** Anger lasts 20-39 seconds: 400 to 780 ticks, both ends included. */
    public static final int MIN_ANGER_TICKS = 400;
    public static final int MAX_ANGER_TICKS = 780;
    /** Aggression starts this many ticks after the stare begins. */
    public static final int AGGRO_DELAY = 5;
    /** A target more than 16 blocks away is approached by teleport once it stayed that far this long. */
    public static final int TELEPORT_DELAY = 30;
    /** Squared distances: frozen while stared at from within 16 blocks, teleports away below 4 blocks. */
    public static final double FREEZE_DISTANCE_SQ = 256.0;
    public static final double FLEE_DISTANCE_SQ = 16.0;
    /** A random teleport draws x and z within 32 blocks and y within -32..31. */
    public static final int TELEPORT_REACH = 32;
    public static final int TELEPORT_TRIES = 64;
    public static final int DEAGGRESSION_TIME = 600;

    /** Random horizontal teleport displacement, in the inclusive interval [-32, 32). */
    public static double randomHorizontalOffset(Random random) {
        return (random.nextDouble() - 0.5) * (TELEPORT_REACH * 2.0);
    }

    /** Random vertical teleport displacement, in the inclusive interval [-32, 32). */
    public static int randomVerticalOffset(Random random) {
        return random.nextInt(TELEPORT_REACH * 2) - TELEPORT_REACH;
    }

    /** The Beta members of {@code #dangerous_for_teleportation}: fire and cactus. */
    public static boolean dangerous(int blockId) {
        return blockId == Block.BEDROCK.id || blockId == Block.FIRE.id || blockId == Block.CACTUS.id
            || blockId == Block.LAVA.id || blockId == Block.FLOWING_LAVA.id;
    }

    public static boolean water(int blockId) {
        return blockId == Block.WATER.id || blockId == Block.FLOWING_WATER.id;
    }

    /** {@code #entities_can_teleport_to}: any block that blocks motion. */
    public static boolean blocksMotion(int blockId) {
        Block block = blockId > 0 && blockId < Block.BLOCKS.length ? Block.BLOCKS[blockId] : null;
        return block != null && block.material.blocksMovement();
    }

    /**
     * Whether a normalised view direction meets the direction to the eyes inside the stare cone. The
     * direction vector is unnormalised; a zero vector never stares.
     */
    public static boolean inStareCone(double lookX, double lookY, double lookZ, double dirX, double dirY, double dirZ) {
        double lookLength = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        double distance = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (lookLength == 0.0 || distance == 0.0) return false;
        double dot = (lookX * dirX + lookY * dirY + lookZ * dirZ) / (lookLength * distance);
        return dot > 1.0 - STARE_CONE / distance;
    }

    /** One draw of the persistent anger time, in ticks. */
    public static int angerTicks(Random random) {
        return MIN_ANGER_TICKS + random.nextInt(MAX_ANGER_TICKS - MIN_ANGER_TICKS + 1);
    }

    /** Block ids of a candidate landing; the world supplies {@code getBlockId}. */
    @FunctionalInterface
    public interface BlockIds {
        int at(int x, int y, int z);
    }

    /** True when a box holds no colliding block, no entity and no liquid; the world supplies the collision query. */
    @FunctionalInterface
    public interface BoxTest {
        boolean test(Box box);
    }

    /**
     * The landing test for a box of the given size placed with its feet at {@code (x, y, z)}: the search
     * starts one block below the feet and descends to the first block that blocks motion, which must be
     * safe; the box itself must be clear of dangerous blocks, collisions and liquids; and the block below
     * the landing must not be water.
     */
    public static boolean canLand(BlockIds blocks, BoxTest free, double x, double y, double z, float width, float height) {
        int blockX = MathHelper.floor(x);
        int blockZ = MathHelper.floor(z);
        int blockY = MathHelper.floor(y) - 1;
        double feet = y;
        while (blockY > 0) {
            int landing = blocks.at(blockX, blockY, blockZ);
            if (blocksMotion(landing)) {
                return landingIsClear(blocks, free, landing, x, feet, z, width, height);
            }
            blockY--;
            feet--;
        }
        return false;
    }

    private static boolean landingIsClear(BlockIds blocks, BoxTest free, int landing, double x, double y, double z, float width, float height) {
        if (dangerous(landing)) return false;
        Box box = Box.create(x - width / 2.0, y, z - width / 2.0, x + width / 2.0, y + height, z + width / 2.0);
        for (int bx = MathHelper.floor(box.minX); bx <= MathHelper.floor(box.maxX); bx++) {
            for (int by = MathHelper.floor(box.minY); by <= MathHelper.floor(box.maxY); by++) {
                for (int bz = MathHelper.floor(box.minZ); bz <= MathHelper.floor(box.maxZ); bz++) {
                    if (dangerous(blocks.at(bx, by, bz))) return false;
                }
            }
        }
        return free.test(box) && !water(blocks.at(MathHelper.floor(x), MathHelper.floor(y) - 1, MathHelper.floor(z)));
    }

    private EndermanRules() {
    }
}
