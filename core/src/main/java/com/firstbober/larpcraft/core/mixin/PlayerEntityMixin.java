package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.data.AttachmentType;
import com.firstbober.larpcraft.core.data.PlayerData;
import com.firstbober.larpcraft.core.data.PlayerDataHolder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries Larpcraft's per-player attachments and saves them with the player. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityMixin implements PlayerDataHolder {
    @Unique
    private Map<AttachmentType<?>, Object> larpcraft$attachments;

    @Override
    public Map<AttachmentType<?>, Object> larpcraft$attachments() {
        if (larpcraft$attachments == null) {
            larpcraft$attachments = new HashMap<>();
        }
        return larpcraft$attachments;
    }

    @Inject(method = "readNbt(Lnet/minecraft/nbt/NbtCompound;)V", at = @At("TAIL"))
    private void larpcraft$readNbt(NbtCompound nbt, CallbackInfo ci) {
        PlayerData.readNbt((PlayerEntity) (Object) this, nbt);
    }

    @Inject(method = "writeNbt(Lnet/minecraft/nbt/NbtCompound;)V", at = @At("TAIL"))
    private void larpcraft$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        PlayerData.writeNbt((PlayerEntity) (Object) this, nbt);
    }
}
