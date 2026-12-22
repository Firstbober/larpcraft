package com.firstbober.larpcraft.creative.mixin.client;

import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads key-event state before KeyboardInput.update copies it into the public movement fields. */
@Mixin(KeyboardInput.class)
public interface KeyboardInputAccessor {
    @Accessor("keys")
    boolean[] larpcraft$keys();
}
