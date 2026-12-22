package com.firstbober.larpcraft.creative.mixin;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.CreativeItems;
import com.firstbober.larpcraft.creative.GameModes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Authority flight landing and the player-aware wrapper for ItemStack's player-less entity-use callback. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityCreativeMixin {
    @Unique private boolean larpcraft$preserveEntityUse;
    @Unique private ItemStack larpcraft$entityUseStack;
    @Unique private int larpcraft$entityUseCount;
    @Unique private int larpcraft$entityUseDamage;
    @Unique private int larpcraft$entityUseSlot;

    /** A world that moves its own player: landing ends flight on its tick. Dedicated servers use applied packets. */
    @Inject(method = "tickMovement()V", at = @At("RETURN"))
    private void larpcraft$finishAuthorityFlightTick(CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!player.world.isRemote && !GameModes.dedicated()) GameModes.tick(player);
    }

    @Inject(method = "onLanding(F)V", at = @At("HEAD"), cancellable = true)
    private void larpcraft$skipMayFlyFall(float fallDistance, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (Abilities.get((PlayerEntity) (Object) this).mayFly()) ci.cancel();
    }

    @Inject(method = "interact(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void larpcraft$captureEntityUse(Entity target, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        ItemStack stack = player.getHand();
        larpcraft$preserveEntityUse = stack != null && CreativeItems.keepsMaterials(player);
        if (larpcraft$preserveEntityUse) {
            larpcraft$entityUseStack = stack;
            larpcraft$entityUseCount = stack.count;
            larpcraft$entityUseDamage = stack.getDamage();
            larpcraft$entityUseSlot = player.inventory.selectedSlot;
        }
    }

    @Inject(method = "interact(Lnet/minecraft/entity/Entity;)V", at = @At("RETURN"))
    private void larpcraft$restoreEntityUse(Entity target, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (!larpcraft$preserveEntityUse) return;

        PlayerEntity player = (PlayerEntity) (Object) this;
        CreativeItems.restore(larpcraft$entityUseStack, larpcraft$entityUseCount, larpcraft$entityUseDamage);
        if (player.inventory.main[larpcraft$entityUseSlot] == null) {
            player.inventory.setStack(larpcraft$entityUseSlot, larpcraft$entityUseStack);
        }
        larpcraft$preserveEntityUse = false;
        larpcraft$entityUseStack = null;
    }
}
