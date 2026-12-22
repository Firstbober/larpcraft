package com.firstbober.larpcraft.creative.mixin;

import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.CreativeItems;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Restores stack count and durability after each player-aware item callback in creative. */
@Mixin(ItemStack.class)
abstract class ItemStackCreativeMixin {
    @Unique private boolean larpcraft$preserveUse;
    @Unique private int larpcraft$useCount;
    @Unique private int larpcraft$useDamage;
    @Unique private boolean larpcraft$preserveUseOnBlock;
    @Unique private int larpcraft$useOnBlockCount;
    @Unique private int larpcraft$useOnBlockDamage;
    @Unique private boolean larpcraft$preservePostHit;
    @Unique private int larpcraft$postHitCount;
    @Unique private int larpcraft$postHitDamage;
    @Unique private boolean larpcraft$preservePostMine;
    @Unique private int larpcraft$postMineCount;
    @Unique private int larpcraft$postMineDamage;

    @Inject(method = "use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"))
    private void larpcraft$captureUse(World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (!CreativeConfig.enabled()) return;
        larpcraft$preserveUse = CreativeItems.keepsMaterials(user);
        if (larpcraft$preserveUse) {
            larpcraft$useCount = ((ItemStack) (Object) this).count;
            larpcraft$useDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;)Lnet/minecraft/item/ItemStack;", at = @At("RETURN"))
    private void larpcraft$restoreUse(World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (!CreativeConfig.enabled()) return;
        if (larpcraft$preserveUse) {
            CreativeItems.restore((ItemStack) (Object) this, larpcraft$useCount, larpcraft$useDamage);
            larpcraft$preserveUse = false;
        }
    }

    @Inject(method = "useOnBlock(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;IIII)Z", at = @At("HEAD"))
    private void larpcraft$captureUseOnBlock(PlayerEntity user, World world, int x, int y, int z, int side,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (!CreativeConfig.enabled()) return;
        larpcraft$preserveUseOnBlock = CreativeItems.keepsMaterials(user);
        if (larpcraft$preserveUseOnBlock) {
            larpcraft$useOnBlockCount = ((ItemStack) (Object) this).count;
            larpcraft$useOnBlockDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "useOnBlock(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;IIII)Z", at = @At("RETURN"))
    private void larpcraft$restoreUseOnBlock(PlayerEntity user, World world, int x, int y, int z, int side,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (!CreativeConfig.enabled()) return;
        if (larpcraft$preserveUseOnBlock) {
            CreativeItems.restore((ItemStack) (Object) this, larpcraft$useOnBlockCount, larpcraft$useOnBlockDamage);
            larpcraft$preserveUseOnBlock = false;
        }
    }

    @Inject(method = "postHit(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("HEAD"))
    private void larpcraft$capturePostHit(LivingEntity target, PlayerEntity attacker, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        larpcraft$preservePostHit = CreativeItems.keepsMaterials(attacker);
        if (larpcraft$preservePostHit) {
            larpcraft$postHitCount = ((ItemStack) (Object) this).count;
            larpcraft$postHitDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "postHit(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("RETURN"))
    private void larpcraft$restorePostHit(LivingEntity target, PlayerEntity attacker, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (larpcraft$preservePostHit) {
            CreativeItems.restore((ItemStack) (Object) this, larpcraft$postHitCount, larpcraft$postHitDamage);
            larpcraft$preservePostHit = false;
        }
    }

    @Inject(method = "postMine(IIIILnet/minecraft/entity/player/PlayerEntity;)V", at = @At("HEAD"))
    private void larpcraft$capturePostMine(int blockId, int x, int y, int z, PlayerEntity miner, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        larpcraft$preservePostMine = CreativeItems.keepsMaterials(miner);
        if (larpcraft$preservePostMine) {
            larpcraft$postMineCount = ((ItemStack) (Object) this).count;
            larpcraft$postMineDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "postMine(IIIILnet/minecraft/entity/player/PlayerEntity;)V", at = @At("RETURN"))
    private void larpcraft$restorePostMine(int blockId, int x, int y, int z, PlayerEntity miner, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (larpcraft$preservePostMine) {
            CreativeItems.restore((ItemStack) (Object) this, larpcraft$postMineCount, larpcraft$postMineDamage);
            larpcraft$preservePostMine = false;
        }
    }
}
