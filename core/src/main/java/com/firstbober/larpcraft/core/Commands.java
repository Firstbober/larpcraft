package com.firstbober.larpcraft.core;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Root commands of Larpcraft jars.
 *
 * <p>b1.7.3 has no command registry: its server executes a fixed chain of names. Core's hook in
 * {@code ServerCommandHandler#executeCommand} offers the line to the registered roots first, so a jar adds a
 * command by registering a root here. Singleplayer runs the same roots through a local context.
 */
public final class Commands {
    /** Who ran the command and what the command can reach. */
    public interface Context {
        /** The player who ran it: the local player in singleplayer, the operator on a server, null at the console. */
        PlayerEntity self();

        /** The world the command acts on: the runner's, or the server's first world at the console. */
        World world();

        /** The named player, or null when the name is blank and there is no self. */
        PlayerEntity player(String name);

        /** Feedback for the runner. */
        void send(String message);
    }

    /** One command word with its execution. */
    public interface Root {
        /** The command word, in lower case. */
        String name();

        /** Runs the command with the text after its word. */
        void run(String arguments, Context context);
    }

    private static final Map<String, Root> ROOTS = new HashMap<>();

    private Commands() {
    }

    /** Registers a root; call from a static initializer, before any world loads. */
    public static void register(Root root) {
        if (ROOTS.putIfAbsent(root.name(), root) != null) {
            throw new IllegalStateException("Command /" + root.name() + " is registered twice");
        }
    }

    /** Whether a root with this name is registered. */
    public static boolean has(String name) {
        return ROOTS.containsKey(name);
    }

    /** Offers a command line to the root named by its first word; true when a root took it. */
    public static boolean dispatch(String line, Context context) {
        String trimmed = line.trim();
        int space = trimmed.indexOf(' ');
        Root root = ROOTS.get((space < 0 ? trimmed : trimmed.substring(0, space)).toLowerCase(Locale.ROOT));
        if (root == null) return false;
        root.run(space < 0 ? "" : trimmed.substring(space + 1).trim(), context);
        return true;
    }
}
