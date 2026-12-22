package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.blocks.BlocksFeature;
import com.firstbober.larpcraft.blocks.FenceGateBlock;
import com.firstbober.larpcraft.blocks.PaneBlock;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.world.World;

/** Drives ordinary block-item placement, gate use and block breaking against the dedicated server. */
@Environment(EnvType.CLIENT)
public final class BlocksMultiplayerClientSmoke {
    private static final long TIMEOUT_MS = 120_000L;
    private static final int RUNWAY_Y = 100;
    private enum Phase { IDLE, JOIN, STAIRS, PANE, SECOND, GATE, OPEN, MELON, SETTLE, BREAK, FINAL, DONE }
    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int baseX, baseZ, breakIndex, settleTicks, retryTicks;
    private static boolean positioned;
    /** Ticks since the current block's dig started; 0 is the start packet, 5 the finish packet. */
    private static int digTicks;
    private static int stairMeta, paneMeta1, paneMeta2, gateOpenMeta, melonMeta;

    private BlocksMultiplayerClientSmoke() { }

    public static void start(Minecraft client, int port) {
        phase = Phase.JOIN;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        breakIndex = settleTicks = retryTicks = digTicks = 0;
        positioned = false;
        ClientPlayerEntity player = client.player;
        if (player == null || !player.world.isRemote) client.setScreen(new ConnectScreen(client, "127.0.0.1", port));
    }

    public static boolean started() { return phase != Phase.IDLE && phase != Phase.DONE; }

    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) { fail(client, "timed out in " + phase); return; }
        if (client.currentScreen instanceof DisconnectedScreen) { fail(client, "connection lost in " + phase); return; }
        ClientPlayerEntity player = client.player;
        if (phase == Phase.JOIN) {
            if (player == null || !player.world.isRemote) return;
            player.releaseAllKeys();
            int spawnX = client.world.getSpawnPos().x;
            int spawnZ = client.world.getSpawnPos().z;

            // The server's teleport packet lands the client 1.62 above the feet target, so only x and z are matched.
            if (Math.abs(player.x - (spawnX + 32.5)) >= 0.01 || Math.abs(player.z - (spawnZ + 0.5)) >= 0.01) return;
            baseX = spawnX + 32;
            baseZ = spawnZ;
            positioned = true;
            if (client.world.getBlockId(x(0), RUNWAY_Y - 1, baseZ + 2) != Block.STONE.id) return;
            phase = Phase.STAIRS;
            return;
        }
        if (player == null) { fail(client, "player disappeared in " + phase); return; }
        World world = client.world;
        ItemStack hand = player.getHand();
        switch (phase) {
            case STAIRS -> {
                if (at(world, BlocksFeature.stoneBrickStairs, 0) && holds(hand, BlocksFeature.glassPane, 2)) phase(Phase.PANE);
                else if (holds(hand, BlocksFeature.stoneBrickStairs, 1)) retryPlace(client, player, BlocksFeature.stoneBrickStairs, 0);
            }
            case PANE -> {
                if (at(world, BlocksFeature.glassPane, 1)) phase(Phase.SECOND);
                else if (holds(hand, BlocksFeature.glassPane, 2)) retryPlace(client, player, BlocksFeature.glassPane, 1);
            }
            case SECOND -> {
                if (panesConnected(world)) phase(Phase.GATE);
                else if (at(world, BlocksFeature.glassPane, 1) && holds(hand, BlocksFeature.glassPane, 1))
                    retryPlace(client, player, BlocksFeature.glassPane, 2);
            }
            case GATE -> {
                if (at(world, BlocksFeature.fenceGate, 3) && hand != null && hand.itemId == Item.STICK.id) phase(Phase.OPEN);
                else if (holds(hand, BlocksFeature.fenceGate, 1)) retryPlace(client, player, BlocksFeature.fenceGate, 3);
            }
            case OPEN -> {
                if (gateOpen(world) && holds(hand, BlocksFeature.melon, 1)) phase(Phase.MELON);
                else if (!gateOpen(world) && hand != null && hand.itemId == Item.STICK.id && retryTicks()) {
                    client.interactionManager.interactBlock(player, world, hand, x(3), RUNWAY_Y, baseZ + 2, 1);
                }
            }
            case MELON -> {
                if (at(world, BlocksFeature.melon, 4) && hand != null && hand.itemId == Item.STICK.id) {
                    phase(Phase.SETTLE);
                    settleTicks = 0;
                }
                else if (holds(hand, BlocksFeature.melon, 1)) retryPlace(client, player, BlocksFeature.melon, 4);
            }
            case SETTLE -> {
                if (allPlaced(world) && ++settleTicks >= 8) {
                    stairMeta = world.getBlockMeta(x(0), 100, baseZ + 2);
                    paneMeta1 = world.getBlockMeta(x(1), 100, baseZ + 2);
                    paneMeta2 = world.getBlockMeta(x(2), 100, baseZ + 2);
                    gateOpenMeta = world.getBlockMeta(x(3), 100, baseZ + 2);
                    melonMeta = world.getBlockMeta(x(4), 100, baseZ + 2);
                    phase(Phase.BREAK);
                }
            }
            case BREAK -> {
                if (breakIndex == 5) { phase(Phase.FINAL); settleTicks = 0; return; }
                int bx = x(breakIndex);
                if (world.getBlockId(bx, RUNWAY_Y, baseZ + 2) == 0) { breakIndex++; digTicks = 0; }
                else if (digTicks++ == 0) {
                    // The press: the start packet. Vanilla cancels its own dig progress every frame without a mouse
                    // button, so the finish packet follows directly and the server mines for the block's own break time.
                    client.interactionManager.attackBlock(bx, RUNWAY_Y, baseZ + 2, 1);
                } else if (digTicks == 5) {
                    client.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(2, bx, RUNWAY_Y, baseZ + 2, 1));
                }
            }
            case FINAL -> { if (allGone(world) && ++settleTicks >= 8) finish(client); }
            default -> { }
        }
    }

    private static void phase(Phase next) { phase = next; retryTicks = 0; }

    private static boolean retryTicks() {
        if (retryTicks == 0) { retryTicks = 9; return true; }
        retryTicks--;
        return false;
    }

    private static void retryPlace(Minecraft client, ClientPlayerEntity player, Block block, int offset) {
        if (retryTicks()) place(client, player, block, offset);
    }

    private static void place(Minecraft client, ClientPlayerEntity player, Block block, int offset) {
        ItemStack hand = player.getHand();
        if (!holds(hand, block, 1)) { fail(client, "missing item for " + coords()); return; }
        client.interactionManager.interactBlock(player, client.world, hand, x(offset), 99, baseZ + 2, 1);
    }

    private static boolean holds(ItemStack stack, Block block, int count) { return stack != null && stack.itemId == block.asItem().id && stack.count >= count; }
    private static boolean at(World world, Block block, int offset) { return world.getBlockId(x(offset), 100, baseZ + 2) == block.id; }
    private static boolean panesConnected(World world) {
        return at(world, BlocksFeature.glassPane, 1) && at(world, BlocksFeature.glassPane, 2)
            && world.getBlockMeta(x(1), 100, baseZ + 2) == 2 && world.getBlockMeta(x(2), 100, baseZ + 2) == 8
            && world.getBlockState(x(1), 100, baseZ + 2).get(PaneBlock.EAST)
            && world.getBlockState(x(2), 100, baseZ + 2).get(PaneBlock.WEST);
    }
    private static boolean gateOpen(World world) {
        int meta = world.getBlockMeta(x(3), 100, baseZ + 2);
        return at(world, BlocksFeature.fenceGate, 3) && FenceGateBlock.isOpen(meta)
            && world.getBlockState(x(3), 100, baseZ + 2).get(FenceGateBlock.OPEN);
    }
    private static boolean allPlaced(World world) {
        return at(world, BlocksFeature.stoneBrickStairs, 0) && panesConnected(world) && gateOpen(world) && at(world, BlocksFeature.melon, 4);
    }
    private static boolean allGone(World world) { for (int i = 0; i < 5; i++) if (world.getBlockId(x(i), 100, baseZ + 2) != 0) return false; return true; }
    private static int x(int offset) { return baseX - 2 + offset; }
    private static String coords() { return positioned ? "stairs=" + x(0) + ",100," + (baseZ + 2) + " panes=" + x(1) + "," + x(2) + ",100," + (baseZ + 2) + " gate=" + x(3) + ",100," + (baseZ + 2) + " melon=" + x(4) + ",100," + (baseZ + 2) : "unassigned"; }

    private static void finish(Minecraft client) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.info("LARPCRAFT-BLOCKS-MULTIPLAYER: CLIENT OK {coordinates={},stairsMeta={},paneMetas=[{},{}],gateOpenMeta={},melonMeta={},allBroken=true}",
            coords(), stairMeta, paneMeta1, paneMeta2, gateOpenMeta, melonMeta);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(0);
    }

    private static void fail(Minecraft client, String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-BLOCKS-MULTIPLAYER: CLIENT FAIL {reason={},coordinates={}}", reason, coords());
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
        System.exit(1);
    }
}
