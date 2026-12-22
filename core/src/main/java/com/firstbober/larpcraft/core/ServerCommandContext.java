package com.firstbober.larpcraft.core;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.world.World;

/**
 * A command context of the dedicated server: the console, or an operator whose line the chat handler let
 * through. Loaded only from core's server-side command hook.
 */
public final class ServerCommandContext implements Commands.Context {
    private final MinecraftServer server;
    private final CommandOutput output;

    public ServerCommandContext(MinecraftServer server, CommandOutput output) {
        this.server = server;
        this.output = output;
    }

    @Override
    public PlayerEntity self() {
        return player(output.getName());
    }

    @Override
    public World world() {
        PlayerEntity self = self();
        return self == null ? server.worlds[0] : self.world;
    }

    @Override
    public PlayerEntity player(String name) {
        return name == null || name.isBlank() ? null : server.playerManager.getPlayer(name);
    }

    @Override
    public void send(String message) {
        output.sendMessage(message);
    }
}
