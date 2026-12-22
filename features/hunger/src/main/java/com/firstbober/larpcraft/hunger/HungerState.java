package com.firstbober.larpcraft.hunger;

import com.firstbober.larpcraft.core.data.AttachmentType;
import com.firstbober.larpcraft.core.data.PlayerData;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;

/**
 * A player's food state: the four values 26.4.1's {@code FoodData} saves, plus the carry that lets Beta's
 * whole-number health receive fractional regeneration.
 *
 * <p>On the authority (a dedicated server, or the client's own world in singleplayer) this is the real
 * state. On a remote world it is the display copy that the server's state packet updates.
 */
public final class HungerState {
    public static final AttachmentType<HungerState> TYPE = new AttachmentType<>(
        "food", HungerState::new, HungerState::write, HungerState::read);

    public int food = 20;
    public float saturation = 5.0F;
    public float exhaustion;
    public int tickTimer;
    /** Health points still owed from fractional regeneration; always below 1. */
    public float regenCarry;

    /** Eating on the authority: ticks left, and the item that was begun. Zero when not eating. Not saved. */
    public int eatTicks;
    public int eatingItem;

    /** Set while the authority applies its own starvation damage, so that damage is not charged. Not saved. */
    public boolean starvationDamage;

    /** Set when starvation killed this player, until the player respawns. Not saved. */
    public boolean starved;

    /** Values last sent to this player's client; negative before the first state packet. Not saved. */
    public int syncedFood = -1;
    public float syncedSaturation = -1.0F;
    public boolean syncedStarved;

    /** The player's state, a fresh one on first access; disabled callers get an unattached default. */
    public static HungerState get(PlayerEntity player) {
        if (!HungerConfig.enabled()) return new HungerState();
        return PlayerData.get(player, TYPE);
    }

    /** Restores the values a new player starts with; eating and sync bookkeeping are left alone. */
    public void reset() {
        food = 20;
        saturation = 5.0F;
        exhaustion = 0.0F;
        tickTimer = 0;
        regenCarry = 0.0F;
    }

    private static NbtCompound write(HungerState state) {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("food", state.food);
        nbt.putFloat("saturation", state.saturation);
        nbt.putFloat("exhaustion", state.exhaustion);
        nbt.putInt("tickTimer", state.tickTimer);
        nbt.putFloat("regenCarry", state.regenCarry);
        return nbt;
    }

    /**
     * Missing keys take a new player's values; stored values are brought back into range. Saturation is not
     * tied to the food level here, as in 26.4.1's {@code readAdditionalSaveData}.
     */
    private static void read(HungerState state, NbtCompound nbt) {
        state.reset();
        if (nbt.contains("food")) state.food = Math.max(0, Math.min(20, nbt.getInt("food")));
        if (nbt.contains("saturation")) state.saturation = Math.max(0.0F, Math.min(20.0F, nbt.getFloat("saturation")));
        if (nbt.contains("exhaustion")) state.exhaustion = Math.max(0.0F, Math.min(40.0F, nbt.getFloat("exhaustion")));
        if (nbt.contains("tickTimer")) state.tickTimer = Math.max(0, Math.min(72000, nbt.getInt("tickTimer")));
        if (nbt.contains("regenCarry")) state.regenCarry = Math.max(0.0F, Math.min(0.99F, nbt.getFloat("regenCarry")));
    }
}
