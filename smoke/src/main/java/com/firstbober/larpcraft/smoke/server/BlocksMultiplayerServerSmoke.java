package com.firstbober.larpcraft.smoke;

import com.firstbober.larpcraft.blocks.BlocksFeature;
import com.firstbober.larpcraft.blocks.FenceGateBlock;
import com.firstbober.larpcraft.blocks.PaneBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/** Dedicated-server companion for the ordinary client block placement and breaking scenario. */
@Environment(EnvType.SERVER)
public final class BlocksMultiplayerServerSmoke {
    private static final long TIMEOUT_MS = 150_000L;
    private static final int RUNWAY_Y = 100;
    private enum Phase { JOIN, STAIRS, PANES, GATE, OPEN, MELON, BREAKS, DISCONNECT, DONE }
    private static Phase phase = Phase.JOIN;
    private static long deadline;
    private static int baseX, baseZ, phaseTicks, stairMeta, paneMeta1, paneMeta2, gateOpenMeta, melonMeta;
    private static boolean positioned;

    private BlocksMultiplayerServerSmoke() { }

    public static void serverTick(MinecraftServer server) {
        if (phase == Phase.DONE) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;
        if (System.currentTimeMillis() > deadline) { fail("timed out in " + phase); return; }
        List<?> players = server.playerManager.players;
        ServerPlayerEntity player = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (phase == Phase.DISCONNECT) { if (player == null) { phase = Phase.DONE; server.stop(); } return; }
        if (player == null) { if (phase != Phase.JOIN) fail("client disconnected in " + phase); return; }
        if (phase == Phase.JOIN) { prepare(player); next(Phase.STAIRS); return; }
        World world = player.world;
        int phaseLimit = phase == Phase.BREAKS ? 1200 : 300;
        if (++phaseTicks > phaseLimit) { fail("timed out in " + phase); return; }
        switch (phase) {
            case STAIRS -> {
                if (!at(world, BlocksFeature.stoneBrickStairs, 0)) return;
                stairMeta = world.getBlockMeta(x(0), RUNWAY_Y, baseZ + 2);
                if (stairMeta < 0 || stairMeta > 7) { fail("invalid stair meta=" + stairMeta); return; }
                give(player, BlocksFeature.glassPane, 2);
                next(Phase.PANES);
            }
            case PANES -> {
                if (!at(world, BlocksFeature.glassPane, 1) || !at(world, BlocksFeature.glassPane, 2)) return;
                paneMeta1 = world.getBlockMeta(x(1), RUNWAY_Y, baseZ + 2);
                paneMeta2 = world.getBlockMeta(x(2), RUNWAY_Y, baseZ + 2);
                if (paneMeta1 != 2 || paneMeta2 != 8
                    || !world.getBlockState(x(1), RUNWAY_Y, baseZ + 2).get(PaneBlock.EAST)
                    || !world.getBlockState(x(2), RUNWAY_Y, baseZ + 2).get(PaneBlock.WEST)) {
                    fail("pane connection meta mismatch " + paneMeta1 + "," + paneMeta2);
                    return;
                }
                give(player, BlocksFeature.fenceGate, 1);
                next(Phase.GATE);
            }
            case GATE -> {
                if (!at(world, BlocksFeature.fenceGate, 3)) return;
                int meta = world.getBlockMeta(x(3), RUNWAY_Y, baseZ + 2);
                var axis = FenceGateBlock.alongX(meta) ? net.modificationstation.stationapi.api.util.math.Direction.Axis.X : net.modificationstation.stationapi.api.util.math.Direction.Axis.Z;
                if (FenceGateBlock.isOpen(meta) || world.getBlockState(x(3), RUNWAY_Y, baseZ + 2).get(FenceGateBlock.AXIS) != axis) {
                    fail("gate closed metadata mismatch " + meta);
                    return;
                }
                give(player, Item.STICK, 1);
                next(Phase.OPEN);
            }
            case OPEN -> {
                if (!at(world, BlocksFeature.fenceGate, 3)) return;
                int meta = world.getBlockMeta(x(3), RUNWAY_Y, baseZ + 2);
                if (!FenceGateBlock.isOpen(meta) || !world.getBlockState(x(3), RUNWAY_Y, baseZ + 2).get(FenceGateBlock.OPEN)) return;
                gateOpenMeta = meta;
                give(player, BlocksFeature.melon, 1);
                next(Phase.MELON);
            }
            case MELON -> {
                if (!at(world, BlocksFeature.melon, 4)) return;
                melonMeta = world.getBlockMeta(x(4), RUNWAY_Y, baseZ + 2);
                if (melonMeta < 0 || melonMeta > 15) { fail("invalid melon meta=" + melonMeta); return; }
                give(player, Item.STICK, 1);
                next(Phase.BREAKS);
            }
            case BREAKS -> {
                if (!allGone(world)) return;
                SmokeChecks.LOGGER.info("LARPCRAFT-BLOCKS-MULTIPLAYER: SERVER OK {coordinates={},stairsMeta={},paneMetas=[{},{}],gateOpenMeta={},melonMeta={},allBroken=true}",
                    coords(), stairMeta, paneMeta1, paneMeta2, gateOpenMeta, melonMeta);
                next(Phase.DISCONNECT);
            }
            default -> { }
        }
    }

    private static void prepare(ServerPlayerEntity player) {
        World world = player.world;
        var site = world.getSpawnPos();
        baseX = site.x + 32;
        baseZ = site.z;
        positioned = true;
        for (int x = baseX - 3; x <= baseX + 3; x++) for (int z = baseZ - 2; z <= baseZ + 8; z++) {
            world.setBlock(x, RUNWAY_Y - 1, z, Block.STONE.id, 0);
            for (int y = RUNWAY_Y; y <= RUNWAY_Y + 5; y++) world.setBlock(x, y, z, 0);
        }
        for (int i = 0; i < player.inventory.main.length; i++) player.inventory.main[i] = null;
        for (int i = 0; i < player.inventory.armor.length; i++) player.inventory.armor[i] = null;
        player.inventory.selectedSlot = 0;
        give(player, BlocksFeature.stoneBrickStairs, 1);
        player.networkHandler.teleport(baseX + 0.5, RUNWAY_Y, baseZ + 0.5, 0.0F, 0.0F);
    }

    private static void give(ServerPlayerEntity player, Block block, int count) { player.inventory.main[0] = new ItemStack(block.asItem(), count); }
    private static void give(ServerPlayerEntity player, Item item, int count) { player.inventory.main[0] = new ItemStack(item, count); }
    private static boolean at(World world, Block block, int offset) { return world.getBlockId(x(offset), RUNWAY_Y, baseZ + 2) == block.id; }
    private static boolean allGone(World world) { for (int i = 0; i < 5; i++) if (world.getBlockId(x(i), RUNWAY_Y, baseZ + 2) != 0) return false; return true; }
    private static int x(int offset) { return baseX - 2 + offset; }
    private static String coords() { return positioned ? "stairs=" + x(0) + ",100," + (baseZ + 2) + " panes=" + x(1) + "," + x(2) + ",100," + (baseZ + 2) + " gate=" + x(3) + ",100," + (baseZ + 2) + " melon=" + x(4) + ",100," + (baseZ + 2) : "unassigned"; }
    private static void next(Phase value) { phase = value; phaseTicks = 0; }

    private static void fail(String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-BLOCKS-MULTIPLAYER: SERVER FAIL {reason={},coordinates={}}", reason, coords());
        Runtime.getRuntime().halt(1);
    }
}
