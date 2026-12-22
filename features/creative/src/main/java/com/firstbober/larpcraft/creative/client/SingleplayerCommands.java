package com.firstbober.larpcraft.creative.client;

import com.firstbober.larpcraft.core.Commands;
import com.firstbober.larpcraft.creative.CreativeConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;

/** Runs Larpcraft command roots in the integrated world's local context. */
public final class SingleplayerCommands {
    private SingleplayerCommands() {
    }

    public static boolean dispatch(Minecraft minecraft, String line) {
        if (!CreativeConfig.enabled()) return false;
        PlayerEntity self = minecraft.player;
        if (self == null || self.world == null || self.world.isRemote) return false;

        LocalContext context = new LocalContext(minecraft, self);
        boolean dispatched = Commands.dispatch(line, context);
        if (!dispatched) context.send("Unknown command");
        return dispatched && !context.usageShown;
    }

    private static final class LocalContext implements Commands.Context {
        private final Minecraft minecraft;
        private final PlayerEntity self;
        private boolean usageShown;

        private LocalContext(Minecraft minecraft, PlayerEntity self) {
            this.minecraft = minecraft;
            this.self = self;
        }

        @Override
        public PlayerEntity self() {
            return this.self;
        }

        @Override
        public net.minecraft.world.World world() {
            return this.self.world;
        }

        @Override
        public PlayerEntity player(String name) {
            return this.self.name.equals(name) ? this.self : null;
        }

        @Override
        public void send(String message) {
            if (message.startsWith("Usage:")) this.usageShown = true;
            this.minecraft.inGameHud.addChatMessage(message);
        }
    }
}
