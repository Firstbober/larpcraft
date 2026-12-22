package com.firstbober.larpcraft.hunger.client;

import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.hunger.CancelEatingC2SPacket;
import com.firstbober.larpcraft.hunger.Eating;
import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;

import java.lang.ref.WeakReference;
import java.util.Random;

/**
 * Client side of eating for the local player: the eat and burp sounds, the prediction of the use timer on a
 * remote world, and the cancel request when the player stops holding use.
 *
 * <p>In singleplayer the client's own world is the authority, so the effects follow
 * {@link HungerState#eatTicks} directly and the prediction never runs.
 */
public final class HungerClient {
    private static final String EAT_SOUND = "larpcraft-hunger:eat";
    private static final String BURP_SOUND = "larpcraft-hunger:burp";

    /** Treated as a held right mouse button; lets smoke runs drive eating without a mouse. */
    public static boolean syntheticUseHeld;

    /** The player the state below belongs to; a new player object (respawn, world switch) resets it. */
    private static WeakReference<PlayerEntity> observedPlayer = new WeakReference<>(null);
    /** Remaining ticks of the local prediction on a remote world; zero when not predicting. */
    private static int predictedTicks;
    /** The count whose effects played last, or -1 when no use is being observed. */
    private static int observedTicks = -1;
    /** The local prediction ran to zero; the server's counter may still echo the tail of that use. */
    private static boolean finishedLocally;
    /** A cancel was sent and the server has not cleared its counter yet: one cancel per use. */
    private static boolean cancelSent;
    /** The client's view of "the local player is eating" on a remote world, for the hand transform. */
    private static boolean localEating;

    static {
        Eating.clientPrediction = HungerClient::startEating;
    }

    // Fabric instantiates entrypoints through their no-argument constructor.
    public HungerClient() {
    }

    /** The client repeated item use on a remote world: predict one full use per hold. */
    public static boolean startEating(PlayerEntity player, ItemStack stack) {
        if (!HungerConfig.enabled()) return false;
        observe(player);
        if (predictedTicks == 0) {
            predictedTicks = HungerConfig.settings().eatTicks();
            observedTicks = -1;
            finishedLocally = false;
            cancelSent = false;
            localEating = true;
        }
        return true;
    }

    /** Runs once per tick at the tail of the local player's movement. */
    public static void tick(Minecraft client) {
        if (!HungerConfig.enabled()) return;
        ClientPlayerEntity player = client.player;
        observe(player);
        localEating = false;
        boolean useHeld = syntheticUseHeld || (client.currentScreen == null && Mouse.isButtonDown(1));

        if (!player.world.isRemote) {
            if (Eating.isEating(player) && !useHeld) {
                Eating.cancel(player);
                observedTicks = -1;
            }
            int ticks = HungerState.get(player).eatTicks;
            if (ticks > 0) {
                playEat(client, player, ticks);
            } else if (observedTicks == 1) {
                playConsume(client, player);
            }
            if (ticks == 0) observedTicks = -1;
            localEating = ticks > 0;
            return;
        }

        int serverTicks = PlayerDataTracker.getUseTicks(player);
        if (serverTicks == 0) {
            cancelSent = false;
            finishedLocally = false;
        }
        if (!useHeld && (predictedTicks > 0 || serverTicks > 0)) {
            predictedTicks = 0;
            observedTicks = -1;
            sendCancel(client);
            return;
        }
        if (predictedTicks == 0 && serverTicks > 0 && !finishedLocally) {
            predictedTicks = serverTicks;
            observedTicks = -1;
        }
        if (predictedTicks > 0) {
            playEat(client, player, predictedTicks);
            predictedTicks--;
            localEating = true;
            if (predictedTicks == 0) {
                playConsume(client, player);
                observedTicks = -1;
                finishedLocally = true;
            }
        }
    }

    /** Whether the first-person hand shows the eating transform for this player. */
    public static boolean isLocalPlayerEating(PlayerEntity player) {
        if (!HungerConfig.enabled()) return false;
        return player.world.isRemote ? localEating : Eating.isEating(player);
    }

    /** Eat sound at the start of a use and every fourth count of it. */
    private static void playEat(Minecraft client, PlayerEntity player, int ticks) {
        if (observedTicks < 0 || ticks % 4 == 0) {
            Random random = client.world.random;
            client.world.playSound(
                player, EAT_SOUND,
                0.5F + 0.5F * random.nextInt(2),
                (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
        }
        observedTicks = ticks;
    }

    /** The use completed: the consume sound, then the player's burp. */
    private static void playConsume(Minecraft client, PlayerEntity player) {
        Random random = client.world.random;
        client.world.playSound(player, EAT_SOUND, 0.5F + 0.5F * random.nextInt(2), (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
        client.world.playSound(player, BURP_SOUND, 0.5F, random.nextFloat() * 0.1F + 0.9F);
    }

    private static void sendCancel(Minecraft client) {
        if (cancelSent) return;
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler == null) return;
        handler.sendPacket(new CancelEatingC2SPacket());
        cancelSent = true;
    }

    private static void observe(PlayerEntity player) {
        if (observedPlayer.get() == player) return;
        observedPlayer = new WeakReference<>(player);
        predictedTicks = 0;
        observedTicks = -1;
        finishedLocally = false;
        cancelSent = false;
        localEating = false;
    }
}
