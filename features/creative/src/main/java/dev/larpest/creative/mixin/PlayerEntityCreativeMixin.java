package dev.larpest.creative.mixin;

import dev.larpest.core.Abilities;
import dev.larpest.creative.CreativeConfig;
import dev.larpest.creative.CreativeItems;
import dev.larpest.creative.GameModes;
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
    @Unique private boolean larpest$preserveEntityUse;
    @Unique private ItemStack larpest$entityUseStack;
    @Unique private int larpest$entityUseCount;
    @Unique private int larpest$entityUseDamage;
    @Unique private int larpest$entityUseSlot;

    /** A world that moves its own player: landing ends flight on its tick. Dedicated servers use applied packets. */
    @Inject(method = "tickMovement()V", at = @At("RETURN"))
    private void larpest$finishAuthorityFlightTick(CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!player.world.isRemote && !GameModes.dedicated()) GameModes.tick(player);
    }

    @Inject(method = "onLanding(F)V", at = @At("HEAD"), cancellable = true)
    private void larpest$skipMayFlyFall(float fallDistance, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (Abilities.get((PlayerEntity) (Object) this).mayFly()) ci.cancel();
    }

    @Inject(method = "interact(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void larpest$captureEntityUse(Entity target, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        ItemStack stack = player.getHand();
        larpest$preserveEntityUse = stack != null && CreativeItems.keepsMaterials(player);
        if (larpest$preserveEntityUse) {
            larpest$entityUseStack = stack;
            larpest$entityUseCount = stack.count;
            larpest$entityUseDamage = stack.getDamage();
            larpest$entityUseSlot = player.inventory.selectedSlot;
        }
    }

    @Inject(method = "interact(Lnet/minecraft/entity/Entity;)V", at = @At("RETURN"))
    private void larpest$restoreEntityUse(Entity target, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (!larpest$preserveEntityUse) return;

        PlayerEntity player = (PlayerEntity) (Object) this;
        CreativeItems.restore(larpest$entityUseStack, larpest$entityUseCount, larpest$entityUseDamage);
        if (player.inventory.main[larpest$entityUseSlot] == null) {
            player.inventory.setStack(larpest$entityUseSlot, larpest$entityUseStack);
        }
        larpest$preserveEntityUse = false;
        larpest$entityUseStack = null;
    }
}
