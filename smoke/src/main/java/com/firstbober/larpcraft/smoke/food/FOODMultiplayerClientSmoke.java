package com.firstbober.larpcraft.smoke.food;

import com.firstbober.larpcraft.food.FoodFeature;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.screen.FurnaceScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Client half of the food loopback: plants the seeds, reads the stem's metadata as the server grows it, digs
 * one melon and counts the slice entities the server drops, opens the server's furnace and watches its raw
 * beef become steak, and collects the item entities that zombies' and chickens' deaths produce.
 */
@Environment(EnvType.CLIENT)
public final class FOODMultiplayerClientSmoke {
    private static final long TIMEOUT_MS = 120_000L;
    private static final int RUNWAY_Y = 100;
    private static final int SETTLE_TICKS = 300;
    private enum Phase {
        IDLE, JOIN, PLANT, META_3, META_7, MELON, DIG, FURNACE, COOK, CLOSE, ZOMBIES, CHICKENS, DONE
    }
    private static final List<Integer> STEM_AGES = new ArrayList<>();
    private static final Set<Integer> SLICES = new HashSet<>();
    private static final Set<Integer> MELON_BLOCKS = new HashSet<>();
    private static final Set<Integer> FLESH = new HashSet<>();
    private static final Set<Integer> ZOMBIE_FEATHERS = new HashSet<>();
    private static final Set<Integer> CHICKEN_FEATHERS = new HashSet<>();
    private static final Set<Integer> CHICKEN_FLESH = new HashSet<>();

    private static Phase phase = Phase.IDLE;
    private static long deadline;
    private static int baseX;
    private static int baseZ;
    private static int phaseTicks;
    private static int retryTicks;
    private static int digTicks;
    private static boolean positioned;
    private static Block melon;
    private static boolean rawSeen;
    private static boolean steakSeen;

    private FOODMultiplayerClientSmoke() {
    }

    public static void start(Minecraft client, int port) {
        phase = Phase.JOIN;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        phaseTicks = retryTicks = digTicks = 0;
        positioned = false;
        rawSeen = steakSeen = false;
        STEM_AGES.clear();
        SLICES.clear();
        MELON_BLOCKS.clear();
        FLESH.clear();
        ZOMBIE_FEATHERS.clear();
        CHICKEN_FEATHERS.clear();
        CHICKEN_FLESH.clear();
        ClientPlayerEntity player = client.player;
        if (player == null || !player.world.isRemote) client.setScreen(new ConnectScreen(client, "127.0.0.1", port));
    }

    public static boolean started() {
        return phase != Phase.IDLE && phase != Phase.DONE;
    }

    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) {
            fail(client, "timed out in " + phase);
            return;
        }
        if (client.currentScreen instanceof DisconnectedScreen) {
            fail(client, "connection lost in " + phase);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (phase == Phase.JOIN) {
            if (player == null || !player.world.isRemote) return;
            player.releaseAllKeys();
            int spawnX = client.world.getSpawnPos().x;
            int spawnZ = client.world.getSpawnPos().z;
            // The server's teleport lands the client 1.62 above the feet target, so only x and z are matched.
            if (Math.abs(player.x - (spawnX + 32.5)) >= 0.01 || Math.abs(player.z - (spawnZ + 0.5)) >= 0.01) return;
            baseX = spawnX + 32;
            baseZ = spawnZ;
            positioned = true;
            melon = Features.isEnabled("larpcraft-blocks")
                ? BlockRegistry.INSTANCE.get(Identifier.of("larpcraft-blocks:melon")) : null;
            if (client.world.getBlockId(baseX, RUNWAY_Y - 1, baseZ + 2) != Block.FARMLAND.id) return;
            phase(Phase.PLANT);
            return;
        }
        if (player == null) {
            fail(client, "player disappeared in " + phase);
            return;
        }
        World world = client.world;
        phaseTicks++;
        observe(world);
        switch (phase) {
            case PLANT -> {
                if (lastAge() == 0) phase(Phase.META_3);
                else if (holdsSeeds(player)) {
                    retry(() -> client.interactionManager.interactBlock(player, world, player.getHand(), baseX, RUNWAY_Y - 1, baseZ + 2, 1));
                }
            }
            case META_3 -> { if (lastAge() == 3) phase(Phase.META_7); }
            case META_7 -> { if (lastAge() == 7) phase(melon != null ? Phase.MELON : Phase.FURNACE); }
            case MELON -> { if (at(world, baseX + 2, melon.id)) phase(Phase.DIG); }
            case DIG -> {
                if (at(world, baseX + 2, 0)) {
                    phase(Phase.FURNACE);
                } else if (digTicks++ == 0) {
                    // The press: the start packet. Vanilla cancels its own dig progress every frame without a mouse
                    // button, so the finish packet follows directly and the server mines the block.
                    client.interactionManager.attackBlock(baseX + 2, RUNWAY_Y, baseZ + 2, 1);
                } else if (digTicks == 5) {
                    client.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(2, baseX + 2, RUNWAY_Y, baseZ + 2, 1));
                }
            }
            case FURNACE -> {
                int furnace = world.getBlockId(baseX + 4, RUNWAY_Y, baseZ + 2);
                if (furnace != Block.FURNACE.id && furnace != Block.LIT_FURNACE.id) return;
                if (player.currentScreenHandler instanceof FurnaceScreenHandler handler) {
                    if (furnaceSlot(handler, 0) != null) {
                        rawSeen = rawSeen || furnaceSlot(handler, 0).itemId == FoodFeature.rawBeef.id;
                        phase(Phase.COOK);
                    }
                } else {
                    retry(() -> client.interactionManager.interactBlock(player, world, player.getHand(), baseX + 4, RUNWAY_Y, baseZ + 2, 1));
                }
            }
            case COOK -> {
                if (!(player.currentScreenHandler instanceof FurnaceScreenHandler handler)) {
                    fail(client, "the furnace window closed before the cooked steak was seen at " + (baseX + 4) + ",100," + (baseZ + 2));
                    return;
                }
                ItemStack input = furnaceSlot(handler, 0);
                ItemStack output = furnaceSlot(handler, 2);
                if (input != null && input.itemId == FoodFeature.rawBeef.id) rawSeen = true;
                if (input == null && output != null && output.itemId == FoodFeature.cookedBeef.id && output.count == 1) steakSeen = true;
                if (rawSeen && steakSeen) phase(Phase.CLOSE);
            }
            case CLOSE -> {
                client.setScreen(null);
                if (!(player.currentScreenHandler instanceof FurnaceScreenHandler)) phase(Phase.ZOMBIES);
            }
            case ZOMBIES -> {
                // The server kills zombies until flesh drops, then clears the drops: wait for both.
                if (!FLESH.isEmpty() && countNear(world, baseX, baseZ + 3) == 0) phase(Phase.CHICKENS);
                else if (phaseTicks > SETTLE_TICKS) phase(Phase.CHICKENS);
            }
            case CHICKENS -> {
                if ((!CHICKEN_FEATHERS.isEmpty() && countNear(world, baseX + 3, baseZ + 3) == 0) || phaseTicks > SETTLE_TICKS) finish(client);
            }
            default -> { }
        }
    }

    /** Records the stem's metadata as it changes and every item entity that appears around the three drop sites. */
    private static void observe(World world) {
        if (at(world, baseX, FoodFeature.melonStem.id)) {
            int age = world.getBlockMeta(baseX, RUNWAY_Y, baseZ + 2);
            if (STEM_AGES.isEmpty() || lastAge() != age) STEM_AGES.add(age);
        }
        for (Object entity : world.entities) {
            if (!(entity instanceof ItemEntity item) || item.dead || item.stack == null) continue;
            int id = item.stack.itemId;
            if (near(item, baseX + 2, baseZ + 2)) {
                if (id == FoodFeature.melonSlice.id) SLICES.add(item.id);
                if (melon != null && id == melon.asItem().id) MELON_BLOCKS.add(item.id);
            } else if (near(item, baseX, baseZ + 3)) {
                if (id == FoodFeature.rottenFlesh.id) FLESH.add(item.id);
                if (id == Item.FEATHER.id) ZOMBIE_FEATHERS.add(item.id);
            } else if (near(item, baseX + 3, baseZ + 3)) {
                if (id == Item.FEATHER.id) CHICKEN_FEATHERS.add(item.id);
                if (id == FoodFeature.rottenFlesh.id) CHICKEN_FLESH.add(item.id);
            }
        }
    }

    private static boolean near(ItemEntity item, int cx, int cz) {
        return Math.abs(item.x - (cx + 0.5)) <= 1.0 && Math.abs(item.z - (cz + 0.5)) <= 1.0;
    }

    private static int countNear(World world, int cx, int cz) {
        int count = 0;
        for (Object entity : world.entities) {
            if (entity instanceof ItemEntity item && !item.dead && near(item, cx, cz)) count++;
        }
        return count;
    }

    private static ItemStack furnaceSlot(FurnaceScreenHandler handler, int index) {
        return handler.slots.get(index) instanceof Slot slot ? slot.getStack() : null;
    }

    private static boolean at(World world, int x, int id) {
        return world.getBlockId(x, RUNWAY_Y, baseZ + 2) == id;
    }

    private static int lastAge() {
        return STEM_AGES.isEmpty() ? -1 : STEM_AGES.get(STEM_AGES.size() - 1);
    }

    private static boolean holdsSeeds(ClientPlayerEntity player) {
        ItemStack hand = player.getHand();
        return hand != null && hand.itemId == FoodFeature.melonSeeds.id && hand.count > 0;
    }

    private static void phase(Phase next) {
        phase = next;
        phaseTicks = 0;
        retryTicks = 0;
        digTicks = 0;
    }

    /** Runs the action once every ten ticks while a phase waits for the server's result. */
    private static void retry(Runnable action) {
        if (retryTicks == 0) {
            retryTicks = 9;
            action.run();
        } else {
            retryTicks--;
        }
    }

    private static void finish(Minecraft client) {
        phase = Phase.DONE;
        List<String> reasons = new ArrayList<>();
        if (!STEM_AGES.equals(List.of(0, 3, 7))) reasons.add("stem ages " + STEM_AGES);
        if (melon != null && (SLICES.size() < 3 || SLICES.size() > 7)) reasons.add("melon slices " + SLICES.size());
        if (!MELON_BLOCKS.isEmpty()) reasons.add("the melon dropped itself");
        if (!rawSeen || !steakSeen) reasons.add("furnace raw=" + rawSeen + " steak=" + steakSeen);
        if (FLESH.isEmpty()) reasons.add("no rotten flesh from zombies");
        if (!ZOMBIE_FEATHERS.isEmpty()) reasons.add("zombies dropped feathers");
        if (CHICKEN_FEATHERS.isEmpty()) reasons.add("no feathers from chickens");
        if (!CHICKEN_FLESH.isEmpty()) reasons.add("chickens dropped rotten flesh");
        Object[] metrics = {coords(), STEM_AGES, melon != null, SLICES.size(), MELON_BLOCKS.size(), rawSeen, steakSeen,
            FLESH.size(), ZOMBIE_FEATHERS.size(), CHICKEN_FEATHERS.size(), CHICKEN_FLESH.size()};
        if (reasons.isEmpty()) {
            SmokeChecks.LOGGER.info("LARPCRAFT-FOOD-MULTIPLAYER: CLIENT OK {coordinates={},stemAges={},melonChecked={},melonSlices={},melonBlocks={},furnaceRawSeen={},furnaceSteakSeen={},zombieFlesh={},zombieFeathers={},chickenFeathers={},chickenFlesh={}}", metrics);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-FOOD-MULTIPLAYER: CLIENT FAIL {reason={},coordinates={},stemAges={},melonSlices={},furnaceRawSeen={},furnaceSteakSeen={},zombieFlesh={},zombieFeathers={},chickenFeathers={},chickenFlesh={}}",
                reasons, coords(), STEM_AGES, SLICES.size(), rawSeen, steakSeen, FLESH.size(), ZOMBIE_FEATHERS.size(), CHICKEN_FEATHERS.size(), CHICKEN_FLESH.size());
        }
        disconnect(client);
        System.exit(reasons.isEmpty() ? 0 : 1);
    }

    private static void fail(Minecraft client, String reason) {
        phase = Phase.DONE;
        SmokeChecks.LOGGER.error("LARPCRAFT-FOOD-MULTIPLAYER: CLIENT FAIL {reason={},coordinates={}}", reason, coords());
        disconnect(client);
        System.exit(1);
    }

    private static void disconnect(Minecraft client) {
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) handler.disconnect();
    }

    private static String coords() {
        return positioned ? "stem=" + baseX + ",100," + (baseZ + 2) + " melon=" + (baseX + 2) + ",100," + (baseZ + 2)
            + " furnace=" + (baseX + 4) + ",100," + (baseZ + 2) : "unassigned";
    }
}
