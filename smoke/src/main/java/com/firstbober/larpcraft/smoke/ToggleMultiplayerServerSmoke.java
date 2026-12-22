package com.firstbober.larpcraft.smoke;

import com.firstbober.larpcraft.core.Commands;
import com.firstbober.larpcraft.core.FeatureMismatch;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.core.data.PlayerData;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Dedicated-server half of the toggle pairs. {@value #LEGACY_OFF}: the sprint, hunger and creative jars
 * are off on both sides; once the client has walked and jumped for a while, none of them left state on the
 * player or commands on the server. {@value #MISMATCH}: the client turned a jar off that the server has
 * on; the login mismatch is observed at disconnect and no player is admitted.
 */
public final class ToggleMultiplayerServerSmoke {
    public static final String LEGACY_OFF = "legacy-off";
    public static final String MISMATCH = "toggle-mismatch";

    /** Outlasts the client's deadline: this clock starts about a minute before the client's. */
    private static final long TIMEOUT_MS = 240_000L;
    /** Ticks after join before the assertions: during the client's walk, which starts 10 ticks after join. */
    private static final int SETTLE_TICKS = 30;
    private static final int FLOOR_Y = 100;
    private static final int RUNWAY_LENGTH = 24;
    private static final int RUNWAY_HALF_WIDTH = 3;
    private static final int RUNWAY_CLEARANCE = 3;

    private static boolean finished;
    private static long deadline;
    private static int ticks;
    private static boolean joined;
    private static boolean passed;
    // Written on the network thread when a login is refused, read on the server thread.
    private static volatile boolean mismatchObserved;
    private static volatile String mismatchReason;
    private static String player;

    private ToggleMultiplayerServerSmoke() {
    }

    /** Records the core login mixin's mismatch disconnect for the early-rejection scenario. */
    public static void loginRejected(String reason) {
        if (!MISMATCH.equals(System.getenv("LARPCRAFT_SMOKE_SCENARIO")) || reason == null
            || !reason.startsWith(FeatureMismatch.PREFIX)) return;
        mismatchObserved = true;
        mismatchReason = reason;
    }

    /** Called at the end of each server tick while multiplayer smoke mode names a toggle scenario. */
    public static void tick(MinecraftServer server) {
        if (finished) return;
        if (deadline == 0L) deadline = System.currentTimeMillis() + TIMEOUT_MS;
        List<?> players = server.playerManager.players;
        ServerPlayerEntity current = players.isEmpty() ? null : (ServerPlayerEntity) players.get(0);
        if (System.currentTimeMillis() > deadline) {
            fail("timed out; joined=" + joined + ", loginMismatchObserved=" + mismatchObserved);
            return;
        }
        if (MISMATCH.equals(System.getenv("LARPCRAFT_SMOKE_SCENARIO"))) {
            mismatchTick(server);
            return;
        }
        if (current == null) {
            if (!joined) return;
            // The client finishes its walk and exits by itself; until then the world stays up.
            if (passed) {
                finished = true;
                server.stop();
            } else {
                fail("the client left " + ticks + " ticks after joining, before the assertions");
            }
            return;
        }
        if (passed) return;
        if (!joined) {
            joined = true;
            player = current.name;
            // A flat stone strip high above the spawn, so the client's walk meets no terrain.
            int x = MathHelper.floor(current.x);
            int z = MathHelper.floor(current.z);
            buildRunway(current.world, x, z);
            current.networkHandler.teleport(x + 0.5, FLOOR_Y, z + 0.5, 0.0F, 0.0F);
            return;
        }
        if (++ticks < SETTLE_TICKS) return;
        Set<String> off = SmokeChecks.off();
        List<String> failures = new ArrayList<>();
        if (off.contains("larpcraft-creative") && Commands.has("gamemode")) {
            failures.add("the gamemode command is registered while larpcraft-creative is off");
        }
        if (off.contains("larpcraft-hunger") && Features.isLoaded("larpcraft-hunger")
            && PlayerData.has(current, com.firstbober.larpcraft.hunger.HungerState.TYPE)) {
            failures.add("hunger state was attached while larpcraft-hunger is off");
        }
        if (PlayerDataTracker.isSprinting(current)) failures.add("the sprint flag reached the server while larpcraft-sprint is off");
        if (!failures.isEmpty()) {
            fail(failures.toString());
            return;
        }
        passed = true;
        SmokeChecks.LOGGER.info("LARPCRAFT-TOGGLE: SERVER OK off={} player={}", off, player);
    }

    /** A flat stone strip high above the spawn, wide enough for a jump; the player arrives facing +z. */
    private static void buildRunway(net.minecraft.world.World world, int x, int z) {
        int x0 = x - RUNWAY_HALF_WIDTH;
        int z0 = z - RUNWAY_HALF_WIDTH;
        for (int bx = x0; bx <= x0 + RUNWAY_HALF_WIDTH * 2; bx++) {
            for (int bz = z0; bz <= z0 + RUNWAY_HALF_WIDTH * 2 + RUNWAY_LENGTH; bz++) {
                world.setBlock(bx, FLOOR_Y - 1, bz, Block.STONE.id);
                for (int by = FLOOR_Y; by <= FLOOR_Y + RUNWAY_CLEARANCE; by++) world.setBlock(bx, by, bz, 0);
            }
        }
    }

    private static void mismatchTick(MinecraftServer server) {
        if (!server.playerManager.players.isEmpty()) {
            fail("a client whose modules differ was admitted to the player list");
            return;
        }
        if (mismatchObserved) {
            finished = true;
            SmokeChecks.LOGGER.info("LARPCRAFT-TOGGLE: SERVER OK rejected before admission reason={} admittedPlayers=0",
                mismatchReason);
            server.stop();
        }
        // A client that never reaches the login stage is reported by the deadline above.
    }

    private static void fail(String reason) {
        finished = true;
        SmokeChecks.LOGGER.error("LARPCRAFT-TOGGLE: SERVER FAIL {}", reason);
        Runtime.getRuntime().halt(1);
    }
}
