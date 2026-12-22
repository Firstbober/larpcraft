package com.firstbober.larpcraft.sprint.mixin;

import com.firstbober.larpcraft.sprint.SprintConfig;
import com.firstbober.larpcraft.sprint.client.SprintClient;
import com.firstbober.larpcraft.sprint.client.SprintInput;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks the sprint key and applies the sprint decision after refreshing input, before movement.
 */
@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerEntityMixin {
    @Shadow
    protected Minecraft minecraft;

    @Unique
    private SprintInput larpcraft$input;

    @Unique
    private SprintInput larpcraft$input() {
        if (larpcraft$input == null) {
            larpcraft$input = new SprintInput();
        }
        return larpcraft$input;
    }

    @Inject(method = "updateKey", at = @At("TAIL"))
    private void larpcraft$trackKey(int key, boolean pressed, CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        SprintClient.updateKey(larpcraft$input(), minecraft.options, key, pressed);
    }

    @Inject(method = "releaseAllKeys", at = @At("TAIL"))
    private void larpcraft$releaseKeys(CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        larpcraft$input().reset();
    }

    @Inject(method = "tickMovement", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/input/Input;update(Lnet/minecraft/entity/player/PlayerEntity;)V", shift = At.Shift.AFTER))
    private void larpcraft$decideSprint(CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        SprintClient.tick((ClientPlayerEntity) (Object) this, larpcraft$input(), minecraft);
    }
}
