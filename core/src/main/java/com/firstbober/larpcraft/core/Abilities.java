package com.firstbober.larpcraft.core;

import com.firstbober.larpcraft.core.data.AttachmentType;
import com.firstbober.larpcraft.core.data.PlayerData;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;

/**
 * Game mode and ability flags of a player, the b1.7.3 stand-in for {@code GameType} plus {@code Abilities}.
 *
 * <p>The state lives in core; {@code larpcraft-creative} is the jar that changes it. Everyone else only reads:
 * sprint consults {@link #mayFly()} and {@link #flying()}, hunger hides its bar when {@link #invulnerable()}.
 */
public final class Abilities {
    public static final AttachmentType<Abilities> TYPE = new AttachmentType<>("abilities", Abilities::new, Abilities::write, Abilities::read);

    private GameMode gameMode = GameMode.SURVIVAL;
    private boolean invulnerable;
    private boolean flying;
    private boolean mayFly;
    private boolean instabuild;
    private boolean mayBuild = true;

    private Abilities() {
    }

    public static Abilities get(PlayerEntity player) {
        return PlayerData.get(player, TYPE);
    }

    public GameMode gameMode() {
        return gameMode;
    }

    public boolean invulnerable() {
        return invulnerable;
    }

    public boolean flying() {
        return flying;
    }

    public boolean mayFly() {
        return mayFly;
    }

    public boolean instabuild() {
        return instabuild;
    }

    public boolean mayBuild() {
        return mayBuild;
    }

    public void setGameMode(GameMode gameMode) {
        this.gameMode = gameMode;
    }

    public void setInvulnerable(boolean invulnerable) {
        this.invulnerable = invulnerable;
    }

    public void setFlying(boolean flying) {
        this.flying = flying;
    }

    public void setMayFly(boolean mayFly) {
        this.mayFly = mayFly;
    }

    public void setInstabuild(boolean instabuild) {
        this.instabuild = instabuild;
    }

    public void setMayBuild(boolean mayBuild) {
        this.mayBuild = mayBuild;
    }

    private static NbtCompound write(Abilities abilities) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("gameMode", abilities.gameMode.name());
        nbt.putBoolean("invulnerable", abilities.invulnerable);
        nbt.putBoolean("flying", abilities.flying);
        nbt.putBoolean("mayFly", abilities.mayFly);
        nbt.putBoolean("instabuild", abilities.instabuild);
        nbt.putBoolean("mayBuild", abilities.mayBuild);
        return nbt;
    }

    private static void read(Abilities abilities, NbtCompound nbt) {
        abilities.gameMode = gameMode(nbt.getString("gameMode"));
        abilities.invulnerable = nbt.getBoolean("invulnerable");
        abilities.flying = nbt.getBoolean("flying");
        abilities.mayFly = nbt.getBoolean("mayFly");
        abilities.instabuild = nbt.getBoolean("instabuild");
        abilities.mayBuild = nbt.getBoolean("mayBuild");
    }

    private static GameMode gameMode(String name) {
        for (GameMode mode : GameMode.values()) {
            if (mode.name().equals(name)) return mode;
        }
        return GameMode.SURVIVAL;
    }
}
