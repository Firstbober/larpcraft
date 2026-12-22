package dev.larpest.sprint.mixin;

import dev.larpest.sprint.SprintConfig;
import dev.larpest.sprint.client.SprintClient;
import dev.larpest.sprint.client.SprintInput;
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
    private SprintInput larpest$input;

    @Unique
    private SprintInput larpest$input() {
        if (larpest$input == null) {
            larpest$input = new SprintInput();
        }
        return larpest$input;
    }

    @Inject(method = "updateKey", at = @At("TAIL"))
    private void larpest$trackKey(int key, boolean pressed, CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        SprintClient.updateKey(larpest$input(), minecraft.options, key, pressed);
    }

    @Inject(method = "releaseAllKeys", at = @At("TAIL"))
    private void larpest$releaseKeys(CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        larpest$input().reset();
    }

    @Inject(method = "tickMovement", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/input/Input;update(Lnet/minecraft/entity/player/PlayerEntity;)V", shift = At.Shift.AFTER))
    private void larpest$decideSprint(CallbackInfo ci) {
        if (!SprintConfig.enabled()) return;
        SprintClient.tick((ClientPlayerEntity) (Object) this, larpest$input(), minecraft);
    }
}
