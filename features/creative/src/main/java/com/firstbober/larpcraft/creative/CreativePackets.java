package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.entity.player.PlayerHelper;
import net.modificationstation.stationapi.api.event.network.packet.PacketRegisterEvent;
import net.modificationstation.stationapi.api.network.packet.ManagedPacket;
import net.modificationstation.stationapi.api.network.packet.PacketType;
import net.modificationstation.stationapi.api.util.Identifier;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The creative feature's packets. Three go from the client to the authority and are validated there; the
 * state packets bring the authority's mode, abilities and inventory back.
 */
public final class CreativePackets {
    /** Sends a packet to a player of a dedicated server; installed by {@link CreativeDedicated}. */
    public static BiConsumer<PlayerEntity, Packet> sender = (player, packet) -> {
    };

    /** Sends a packet for the local player; installed by the client entrypoint. A no-op elsewhere. */
    public static Consumer<Packet> client = packet -> {
    };

    private CreativePackets() {
    }

    public static void register(PacketRegisterEvent event) {
        if (!CreativeConfig.enabled()) return;
        event.register(Identifier.of("larpcraft-creative:state"), GameModeStateS2CPacket.TYPE);
        event.register(Identifier.of("larpcraft-creative:inventory_sync"), InventorySyncS2CPacket.TYPE);
        event.register(Identifier.of("larpcraft-creative:flight"), FlightToggleC2SPacket.TYPE);
        event.register(Identifier.of("larpcraft-creative:inventory"), CreativeInventoryC2SPacket.TYPE);
        event.register(Identifier.of("larpcraft-creative:pick"), PickBlockC2SPacket.TYPE);
    }

    /** Authority: tells the owner's client its mode and abilities. */
    public static void sync(PlayerEntity player) {
        if (!CreativeConfig.enabled()) return;
        sender.accept(player, GameModeStateS2CPacket.of(player));
    }

    /** Client: asks the authority to toggle flight. */
    public static void sendFlightToggle() {
        if (!CreativeConfig.enabled()) return;
        client.accept(new FlightToggleC2SPacket());
    }

    /** Client: pushes the whole local inventory to the authority, which accepts it only in creative. */
    public static void sendInventory(PlayerInventory inventory) {
        if (!CreativeConfig.enabled()) return;
        client.accept(new CreativeInventoryC2SPacket(inventory));
    }

    /** Client: asks the authority to pick the block at a position. */
    public static void sendPickBlock(int x, int y, int z) {
        if (!CreativeConfig.enabled()) return;
        client.accept(new PickBlockC2SPacket(x, y, z));
    }

    /** Client → server: the local player pressed jump in the air and asks for flight to toggle. */
    public static final class FlightToggleC2SPacket extends Packet implements ManagedPacket<FlightToggleC2SPacket> {
        public static final PacketType<FlightToggleC2SPacket> TYPE =
            PacketType.builder(false, true, FlightToggleC2SPacket::new).build();

        public FlightToggleC2SPacket() {
        }

        @Override
        public PacketType<FlightToggleC2SPacket> getType() {
            return TYPE;
        }

        @Override
        public void read(DataInputStream input) {
        }

        @Override
        public void write(DataOutputStream output) {
        }

        @Override
        public void apply(NetworkHandler handler) {
            if (!CreativeConfig.enabled()) return;
            PlayerEntity player = PlayerHelper.getPlayerFromPacketHandler(handler);
            if (player != null) GameModes.toggleFlight(player);
        }

        @Override
        public int size() {
            return 0;
        }
    }

    /**
     * Client → server: the creative inventory's result. The authority takes it only from a player who may
     * build instantly, clipping every stack to a known item of a legal size; anyone else gets the
     * authority's inventory back instead.
     */
    public static final class CreativeInventoryC2SPacket extends Packet
        implements ManagedPacket<CreativeInventoryC2SPacket> {
        public static final PacketType<CreativeInventoryC2SPacket> TYPE =
            PacketType.builder(false, true, CreativeInventoryC2SPacket::new).build();

        private ItemStack[] stacks = new ItemStack[InventoryStacks.SLOTS];

        public CreativeInventoryC2SPacket() {
        }

        public CreativeInventoryC2SPacket(PlayerInventory inventory) {
            stacks = InventoryStacks.capture(inventory);
        }

        @Override
        public PacketType<CreativeInventoryC2SPacket> getType() {
            return TYPE;
        }

        @Override
        public void read(DataInputStream input) {
            stacks = InventoryStacks.read(input);
        }

        @Override
        public void write(DataOutputStream output) {
            InventoryStacks.write(stacks, output);
        }

        @Override
        public void apply(NetworkHandler handler) {
            if (!CreativeConfig.enabled()) return;
            PlayerEntity player = PlayerHelper.getPlayerFromPacketHandler(handler);
            if (player == null) return;
            if (!Abilities.get(player).instabuild()) {
                sender.accept(player, new InventorySyncS2CPacket(player.inventory));
                return;
            }
            for (int slot = 0; slot < stacks.length; slot++) {
                stacks[slot] = InventoryStacks.sanitized(stacks[slot]);
            }
            InventoryStacks.applyTo(stacks, player.inventory);
        }

        @Override
        public int size() {
            return InventoryStacks.size(stacks);
        }
    }

    /** Client → server: pick the block at a position, within the player's reach and mode. */
    public static final class PickBlockC2SPacket extends Packet implements ManagedPacket<PickBlockC2SPacket> {
        public static final PacketType<PickBlockC2SPacket> TYPE =
            PacketType.builder(false, true, PickBlockC2SPacket::new).build();

        /** 26.4.1 {@code Player#DEFAULT_BLOCK_INTERACTION_RANGE}, the reach of a survival pick. */
        private static final double SURVIVAL_REACH = 4.5;

        private int x;
        private int y;
        private int z;

        public PickBlockC2SPacket() {
        }

        public PickBlockC2SPacket(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public PacketType<PickBlockC2SPacket> getType() {
            return TYPE;
        }

        @Override
        public void read(DataInputStream input) {
            try {
                x = input.readInt();
                y = input.readInt();
                z = input.readInt();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void write(DataOutputStream output) {
            try {
                output.writeInt(x);
                output.writeInt(y);
                output.writeInt(z);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void apply(NetworkHandler handler) {
            if (!CreativeConfig.enabled()) return;
            PlayerEntity player = PlayerHelper.getPlayerFromPacketHandler(handler);
            if (player == null || player.world.getBlockId(x, y, z) == 0) return;
            boolean creative = Abilities.get(player).instabuild();
            double reach = creative ? CreativeRules.CREATIVE_REACH : SURVIVAL_REACH;
            double dx = x + 0.5 - player.x;
            double dy = y + 0.5 - player.y;
            double dz = z + 0.5 - player.z;
            if (dx * dx + dy * dy + dz * dz > reach * reach) return;
            PickBlock.pick(player, PickBlock.targetItem(player, player.world, x, y, z),
                creative ? player.world.getBlockMeta(x, y, z) : 0);
        }

        @Override
        public int size() {
            return 12;
        }
    }
}
