package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Commands;
import com.firstbober.larpcraft.core.GameMode;
import net.minecraft.entity.player.PlayerEntity;

import java.util.Locale;

/** {@code /gamemode} and {@code /defaultgamemode} of 26.4.1, as Larpcraft command roots. */
public final class GameModeCommands {
    private static final String USAGE = "Usage: /gamemode <survival|creative> [player]";

    private GameModeCommands() {
    }

    public static void register() {
        if (!CreativeConfig.enabled()) return;
        Commands.register(new Commands.Root() {
            @Override
            public String name() {
                return "gamemode";
            }

            @Override
            public void run(String arguments, Commands.Context context) {
                if (!CreativeConfig.enabled()) return;
                gameMode(arguments, context);
            }
        });
        Commands.register(new Commands.Root() {
            @Override
            public String name() {
                return "defaultgamemode";
            }

            @Override
            public void run(String arguments, Commands.Context context) {
                if (!CreativeConfig.enabled()) return;
                defaultGameMode(arguments, context);
            }
        });
    }

    /** {@code /gamemode <mode> [player]}: the runner's own mode, or another player's. */
    private static void gameMode(String arguments, Commands.Context context) {
        String[] words = arguments.split(" ");
        GameMode mode = parseOrReport(words[0], context, USAGE);
        if (mode == null) return;

        PlayerEntity target;
        if (words.length > 1) {
            target = context.player(words[1]);
            if (target == null) {
                context.send("There is no player named '" + words[1] + "'");
                return;
            }
        } else {
            target = context.self();
            if (target == null) {
                context.send(USAGE);
                return;
            }
        }
        GameModes.set(target, mode);
        context.send(target == context.self()
            ? "Your game mode has been updated to " + name(mode)
            : "Set " + target.name + "'s game mode to " + name(mode));
    }

    /** {@code /defaultgamemode <mode>}: the mode the world starts new players in. */
    private static void defaultGameMode(String arguments, Commands.Context context) {
        String usage = "Usage: /defaultgamemode <survival|creative>";
        GameMode mode = parseOrReport(arguments.split(" ")[0], context, usage);
        if (mode == null) return;
        WorldDefaults.set(context.world(), mode);
        context.send("The default game mode is now " + name(mode));
    }

    /** The parsed mode, or null after telling the runner what went wrong. */
    private static GameMode parseOrReport(String word, Commands.Context context, String usage) {
        GameMode mode = CreativeRules.parse(word);
        if (mode != null) return mode;
        context.send(word.isEmpty() ? usage
            : "'" + word + "' is not a Larpcraft game mode; Larpcraft has survival and creative");
        return null;
    }

    private static String name(GameMode mode) {
        return mode.name().charAt(0) + mode.name().substring(1).toLowerCase(Locale.ROOT);
    }
}
