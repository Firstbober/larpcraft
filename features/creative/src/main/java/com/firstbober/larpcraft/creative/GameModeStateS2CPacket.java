package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.GameMode;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.modificationstation.stationapi.api.network.packet.ManagedPacket;
import net.modificationstation.stationapi.api.network.packet.PacketType;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Server → client: the owner's authoritative mode and abilities, on join, on a mode change and on a flight
 * toggle. On a remote world the client's {@code Abilities} is the display copy this packet writes.
 */
public final class GameModeStateS2CPacket extends Packet implements ManagedPacket<GameModeStateS2CPacket> {
    public static final PacketType<GameModeStateS2CPacket> TYPE =
        PacketType.builder(true, false, GameModeStateS2CPacket::new).build();

    private static final int INVULNERABLE = 1;
    private static final int FLYING = 1 << 1;
    private static final int MAY_FLY = 1 << 2;
    private static final int INSTABUILD = 1 << 3;
    private static final int MAY_BUILD = 1 << 4;

    private GameMode mode = GameMode.SURVIVAL;
    private int flags;

    public GameModeStateS2CPacket() {
    }

    static GameModeStateS2CPacket of(PlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        return new GameModeStateS2CPacket(abilities.gameMode(),
            (abilities.invulnerable() ? INVULNERABLE : 0) | (abilities.flying() ? FLYING : 0)
                | (abilities.mayFly() ? MAY_FLY : 0) | (abilities.instabuild() ? INSTABUILD : 0)
                | (abilities.mayBuild() ? MAY_BUILD : 0));
    }

    private GameModeStateS2CPacket(GameMode mode, int flags) {
        this.mode = mode;
        this.flags = flags;
    }

    public GameMode mode() {
        return mode;
    }

    /** Writes the state into the player's abilities on the receiving side. */
    public void applyTo(PlayerEntity player) {
        Abilities abilities = Abilities.get(player);
        abilities.setGameMode(mode);
        abilities.setInvulnerable((flags & INVULNERABLE) != 0);
        abilities.setFlying((flags & FLYING) != 0);
        abilities.setMayFly((flags & MAY_FLY) != 0);
        abilities.setInstabuild((flags & INSTABUILD) != 0);
        abilities.setMayBuild((flags & MAY_BUILD) != 0);
    }

    @Override
    public PacketType<GameModeStateS2CPacket> getType() {
        return TYPE;
    }

    @Override
    public void read(DataInputStream input) {
        try {
            mode = GameMode.values()[input.readByte()];
            flags = input.readByte();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void write(DataOutputStream output) {
        try {
            output.writeByte(mode.ordinal());
            output.writeByte(flags);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void apply(NetworkHandler handler) {
        ((GameStateListener) handler).onGameState(this);
    }

    @Override
    public int size() {
        return 2;
    }
}
