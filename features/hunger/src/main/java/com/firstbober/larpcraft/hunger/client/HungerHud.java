package com.firstbober.larpcraft.hunger.client;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.hunger.HungerConfig;
import com.firstbober.larpcraft.hunger.HungerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.ScreenScaler;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.modificationstation.stationapi.api.client.texture.StationTextureManager;
import net.modificationstation.stationapi.api.util.Identifier;
import org.lwjgl.opengl.GL11;

/**
 * The food row of the HUD: ten 9x9 icons, two food each, full/half/empty, on the row the air bubbles
 * occupy on the left (hearts and armour share the row below).
 *
 * <p>Called from {@code InGameHud#render} after the air row while vanilla's HUD blending is still active
 * and {@code /gui/icons.png} is bound; that binding is restored on return.
 */
public final class HungerHud {
    private static final Identifier FOOD_TEXTURE = Identifier.of("larpcraft-hunger:textures/gui/hunger/food.png");
    private static final String ICONS_TEXTURE = "/gui/icons.png";
    private static final int SLOTS = 10;
    private static final int SLOT_PITCH = 8;
    private static final int ICON_SIZE = 9;
    /** Scaled height minus this is the row's top. */
    private static final int ROW_OFFSET = 41;

    private HungerHud() {
    }

    public static void render(InGameHud hud, Minecraft client) {
        if (!HungerConfig.enabled()) return;
        ClientPlayerEntity player = client.player;
        if (player == null || Abilities.get(player).invulnerable() || !client.interactionManager.canBeRendered()) {
            return;
        }

        HungerState state = HungerState.get(player);
        ScreenScaler scaler = new ScreenScaler(client.options, client.displayWidth, client.displayHeight);
        int right = scaler.getScaledWidth() / 2 + 91;
        int top = scaler.getScaledHeight() - ROW_OFFSET;
        // Without saturation the icons shake on every multiple of a period that shortens as food falls.
        int period = state.food * 3 + 1;
        boolean shake = state.saturation <= 0.0F && player.age % period == 0;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        StationTextureManager.get(client.textureManager).bindTexture(FOOD_TEXTURE);
        for (int slot = 0; slot < SLOTS; slot++) {
            int points = state.food - slot * 2;
            int u = points >= 2 ? 0 : points == 1 ? ICON_SIZE : ICON_SIZE * 2;
            int offset = shake ? Math.floorMod((player.age * 0x9E3779B9 + slot * 0x85EBCA77) >>> 1, 3) - 1 : 0;
            hud.drawTexture(right - slot * SLOT_PITCH - ICON_SIZE, top + offset, u, 0, ICON_SIZE, ICON_SIZE);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, client.textureManager.getTextureId(ICONS_TEXTURE));
    }
}
