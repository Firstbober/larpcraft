package com.firstbober.larpcraft.hunger;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.FoodState;
import com.firstbober.larpcraft.core.PlayerAttack;
import com.firstbober.larpcraft.core.PlayerDamage;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;

/** Authoritative ticking and exhaustion sources for hunger; loads on the client too, so it names no server-only class. */
public final class HungerServer {
    public static final FoodState.Provider PROVIDER = new FoodState.Provider() {
        @Override
        public int foodLevel(PlayerEntity player) {
            return HungerState.get(player).food;
        }

        @Override
        public void addExhaustion(PlayerEntity player, float amount) {
            HungerServer.addExhaustion(player, amount);
        }
    };

    private HungerServer() {
    }

    /** Advances one authoritative player's use and hunger state, then sends any hunger-state update. */
    public static void tick(PlayerEntity player) {
        if (!HungerConfig.enabled()) return;
        Eating.tick(player);
        HungerState state = HungerState.get(player);
        HungerRules.Tick result = HungerRules.tick(state, HungerConfig.settings(), player.world.difficulty,
            player.health, player.isAlive() && player.health < 20, player.age);
        if (result.heal() > 0) player.heal(result.heal());
        if (result.starvationDamage()) {
            state.starvationDamage = true;
            try {
                player.damage(null, 1);
            } finally {
                state.starvationDamage = false;
            }
            if (!player.isAlive()) state.starved = true;
        }
        HungerPackets.sync(player);
    }

    /** Applies a scaled exhaustion source unless this player cannot be exhausted. */
    public static void addExhaustion(PlayerEntity player, float amount) {
        if (!HungerConfig.enabled()) return;
        if (amount == 0.0F || !player.isAlive() || Abilities.get(player).invulnerable()) return;
        HungerRules.addExhaustion(HungerState.get(player), HungerConfig.settings(), amount);
    }

    /**
     * Damage that lowered the player's health costs exhaustion, except this jar's own starvation, and ends
     * any eating in progress.
     */
    public static void onDamaged(PlayerDamage.Hit hit) {
        PlayerEntity player = hit.player();
        if (player.world.isRemote || !hit.applied() || HungerState.get(player).starvationDamage) return;
        Eating.cancel(player);
        addExhaustion(player, 0.1F);
    }

    /** Charges a successful melee hit that knocked its target back. */
    public static void onMeleeHit(PlayerAttack.Hit hit) {
        PlayerEntity player = hit.player();
        if (!player.world.isRemote && hit.knockedBack()) addExhaustion(player, 0.1F);
    }

    /** Charges horizontal swim distance, rounded to centimetres like the server movement statistics. */
    public static void chargeSwim(PlayerEntity player, double dx, double dz) {
        if (!HungerConfig.enabled()) return;
        if (!player.isInFluid(Material.WATER)) return;
        int centimetres = (int) Math.round(Math.sqrt(dx * dx + dz * dz) * 100.0);
        addExhaustion(player, 0.01F * centimetres * 0.01F);
    }
}
