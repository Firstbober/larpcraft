package dev.larpest.core.mixin;

import dev.larpest.core.data.AttachmentType;
import dev.larpest.core.data.PlayerData;
import dev.larpest.core.data.PlayerDataHolder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries Larpest's per-player attachments and saves them with the player. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityMixin implements PlayerDataHolder {
    @Unique
    private Map<AttachmentType<?>, Object> larpest$attachments;

    @Override
    public Map<AttachmentType<?>, Object> larpest$attachments() {
        if (larpest$attachments == null) {
            larpest$attachments = new HashMap<>();
        }
        return larpest$attachments;
    }

    @Inject(method = "readNbt(Lnet/minecraft/nbt/NbtCompound;)V", at = @At("TAIL"))
    private void larpest$readNbt(NbtCompound nbt, CallbackInfo ci) {
        PlayerData.readNbt((PlayerEntity) (Object) this, nbt);
    }

    @Inject(method = "writeNbt(Lnet/minecraft/nbt/NbtCompound;)V", at = @At("TAIL"))
    private void larpest$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        PlayerData.writeNbt((PlayerEntity) (Object) this, nbt);
    }
}
