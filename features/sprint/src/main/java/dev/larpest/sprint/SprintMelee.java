package dev.larpest.sprint;

import dev.larpest.core.PlayerAttack;
import dev.larpest.core.PlayerDataTracker;
import net.minecraft.entity.LivingEntity;

/** Melee combat rule of sprinting, on whichever side is authoritative. */
public final class SprintMelee {
    private SprintMelee() {
    }

    /** A sprint ends on a melee hit that knocked the target back, not on incoming damage. */
    public static void onMeleeHit(PlayerAttack.Hit hit) {
        if (!SprintConfig.enabled()) return;
        if (!hit.player().world.isRemote && hit.knockedBack() && hit.target() instanceof LivingEntity) {
            PlayerDataTracker.setSprinting(hit.player(), false);
        }
    }
}
