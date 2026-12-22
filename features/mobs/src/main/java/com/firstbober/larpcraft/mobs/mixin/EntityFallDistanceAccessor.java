package com.firstbober.larpcraft.mobs.mixin;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the thrown pearl clear its owner's fall distance, which {@code Entity} keeps protected. */
@Mixin(Entity.class)
public interface EntityFallDistanceAccessor {
    @Accessor("fallDistance")
    void larpcraft$setFallDistance(float fallDistance);
}
