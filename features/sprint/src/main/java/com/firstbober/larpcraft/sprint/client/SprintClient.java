package com.firstbober.larpcraft.sprint.client;

import com.firstbober.larpcraft.core.PlayerDataTracker;
import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.SprintC2SPacket;
import com.firstbober.larpcraft.sprint.SprintLogic;
import com.firstbober.larpcraft.sprint.SprintRules;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.modificationstation.stationapi.api.client.event.option.KeyBindingRegisterEvent;

/**
 * Client side of sprinting for the local player: the sprint key, and the start/stop decisions of
 * 26.4.1's {@code LocalPlayer#aiStep}. The result is applied to the local player at once; in multiplayer
 * the transition is sent to the server for validation and replication.
 */
public final class SprintClient {
    /** Translation key of the sprint key; the label comes from this jar's language file. */
    public static final String SPRINT_KEY_NAME = "key.larpcraft-sprint.sprint";

    /** Left Control, 26.4.1's default for {@code key.sprint}. */
    public static final int SPRINT_KEY_DEFAULT = 29;

    /** The registered binding; its code follows rebinding in Controls. */
    public static KeyBinding sprintKey;

    // Fabric instantiates entrypoints through their no-argument constructor.
    public SprintClient() {
    }

    @EventListener
    public static void registerKeys(KeyBindingRegisterEvent event) {
        if (!SprintConfig.enabled()) return;
        sprintKey = new KeyBinding(SPRINT_KEY_NAME, SPRINT_KEY_DEFAULT);
        event.register(sprintKey);
    }

    /** One keyboard event for the local player. */
    public static void updateKey(SprintInput input, GameOptions options, int key, boolean pressed) {
        if (sprintKey != null && key == sprintKey.code) {
            if (pressed && !input.sprintKeyHeld && SprintConfig.toggleSprint()) {
                input.sprintToggled = !input.sprintToggled;
            }
            input.sprintKeyHeld = pressed;
        }
        if (key == options.backKey.code) {
            input.backKey = pressed;
        }
    }

    /** Runs once per tick, after this tick's input was read and before it is applied. */
    public static void tick(ClientPlayerEntity player, SprintInput input, Minecraft client) {
        Input keys = player.input;
        boolean forward = keys.movementForward > 1.0E-5F;
        boolean sneaking = keys.sneaking;
        boolean toggle = SprintConfig.toggleSprint();
        if (!toggle) input.sprintToggled = false;
        boolean sprintKeyWanted = toggle ? input.sprintToggled : input.sprintKeyHeld;
        boolean wasSprinting = PlayerDataTracker.isSprinting(player);
        boolean eligible = !sneaking && SprintLogic.canSprint(player);
        int window = SprintConfig.doubleTapWindow();
        input.triggerTime = eligible && !input.backKey ? Math.min(input.triggerTime, window) : 0;
        boolean sprinting = false;
        if (eligible && forward && !stopsOnCollision(player, input)) {
            if (wasSprinting) {
                sprinting = !input.startedWithKey || sprintKeyWanted;
            } else if (sprintKeyWanted) {
                sprinting = true;
                input.startedWithKey = true;
                input.triggerTime = 0;
            } else if (!input.hadForwardImpulse) {
                sprinting = input.triggerTime > 0;
                input.startedWithKey = false;
                input.triggerTime = sprinting ? 0 : window + 1;
            }
        }
        if (wasSprinting != sprinting) {
            requestSprint(player, client, sprinting);
        }

        input.hadForwardImpulse = forward;
        input.lastSideways = keys.movementSideways;
        input.lastForward = keys.movementForward;
        input.lastYaw = player.yaw;
        input.lastX = player.x;
        input.lastZ = player.z;
        if (input.triggerTime > 0) input.triggerTime--;
    }

    private static void requestSprint(ClientPlayerEntity player, Minecraft client, boolean sprinting) {
        PlayerDataTracker.setSprinting(player, sprinting);
        ClientNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) {
            handler.sendPacket(new SprintC2SPacket(sprinting));
        }
    }

    /** A collision ends sprint unless the movement that did happen was within 8 degrees of the input. */
    private static boolean stopsOnCollision(ClientPlayerEntity player, SprintInput input) {
        if (!player.horizontalCollision || Double.isNaN(input.lastX)) return false;
        double wantedX = SprintRules.wantedX(input.lastSideways, input.lastForward, input.lastYaw);
        double wantedZ = SprintRules.wantedZ(input.lastSideways, input.lastForward, input.lastYaw);
        return !SprintRules.isCollisionMinor(wantedX, wantedZ, player.x - input.lastX, player.z - input.lastZ);
    }
}
