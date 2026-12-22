package com.firstbober.larpcraft.smoke.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public final class SmokeWorld {
    private static final int RUNWAY_START_OFFSET = 2;
    private static final int RUNWAY_HEADROOM = 5;

    private SmokeWorld() {
    }

    public static void startSingleplayer(Minecraft client, String directory, String name, long seed) {
        client.setScreen(null);
        client.getWorldStorageSource().delete(directory);
        // Vanilla's world-creation screen installs the singleplayer manager before startGame calls setWorld.
        client.interactionManager = new SingleplayerInteractionManager(client);
        client.startGame(directory, name, seed);
        client.setScreen(null);
        client.paused = false;
    }

    public static int spawnTopY(World world, int centerX, int spawnZ) {
        world.getChunkFromPos(centerX, spawnZ);
        return world.getTopY(centerX, spawnZ);
    }

    public static void buildRunway(World world, int centerX, int spawnZ, int floorY, int length, int halfWidth) {
        int startZ = spawnZ - RUNWAY_START_OFFSET;
        int wallZ = spawnZ + length;
        for (int x = centerX - halfWidth; x <= centerX + halfWidth; x++) {
            for (int z = startZ; z <= wallZ; z++) {
                world.setBlock(x, floorY, z, Block.STONE.id);
                for (int y = floorY + 1; y <= floorY + RUNWAY_HEADROOM; y++) {
                    world.setBlock(x, y, z, z == wallZ ? Block.STONE.id : 0);
                }
            }
        }
    }

    public static boolean runwayMatches(World world, int centerX, int spawnZ, int floorY, int length, int halfWidth) {
        int startZ = spawnZ - RUNWAY_START_OFFSET;
        int wallZ = spawnZ + length;
        for (int x = centerX - halfWidth; x <= centerX + halfWidth; x++) {
            for (int z = startZ; z <= wallZ; z++) {
                if (world.getBlockId(x, floorY, z) != Block.STONE.id) return false;
                int expected = z == wallZ ? Block.STONE.id : 0;
                for (int y = floorY + 1; y <= floorY + RUNWAY_HEADROOM; y++) {
                    if (world.getBlockId(x, y, z) != expected) return false;
                }
            }
        }
        return true;
    }

    public static void placeAtRunwayStart(ClientPlayerEntity player, int centerX, int spawnZ, int floorY) {
        placeAt(player, centerX + 0.5, floorY + 1 + player.standingEyeHeight + 0.1, spawnZ + 0.5);
    }

    public static void placeAt(ClientPlayerEntity player, double x, double y, double z) {
        player.velocityX = 0.0;
        player.velocityY = 0.0;
        player.velocityZ = 0.0;
        player.setPositionAndAngles(x, y, z, 0.0F, 0.0F);
    }

    public static String screenshot(Minecraft client) {
        return Screenshot.take(Minecraft.getRunDirectory(), client.displayWidth, client.displayHeight);
    }
}
