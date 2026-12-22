package com.firstbober.larpcraft.smoke.mixin.client;

import net.minecraft.client.gui.screen.DisconnectedScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Dev-only: the disconnect reason shown to the player, for the module mismatch verdict. */
@Mixin(DisconnectedScreen.class)
public interface DisconnectedScreenAccessor {
    @Accessor("reason")
    String larpcraft$reason();
}
