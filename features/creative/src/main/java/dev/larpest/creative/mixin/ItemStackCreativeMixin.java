package dev.larpest.creative.mixin;

import dev.larpest.creative.CreativeConfig;
import dev.larpest.creative.CreativeItems;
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
    @Unique private boolean larpest$preserveUse;
    @Unique private int larpest$useCount;
    @Unique private int larpest$useDamage;
    @Unique private boolean larpest$preserveUseOnBlock;
    @Unique private int larpest$useOnBlockCount;
    @Unique private int larpest$useOnBlockDamage;
    @Unique private boolean larpest$preservePostHit;
    @Unique private int larpest$postHitCount;
    @Unique private int larpest$postHitDamage;
    @Unique private boolean larpest$preservePostMine;
    @Unique private int larpest$postMineCount;
    @Unique private int larpest$postMineDamage;

    @Inject(method = "use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"))
    private void larpest$captureUse(World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (!CreativeConfig.enabled()) return;
        larpest$preserveUse = CreativeItems.keepsMaterials(user);
        if (larpest$preserveUse) {
            larpest$useCount = ((ItemStack) (Object) this).count;
            larpest$useDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "use(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;)Lnet/minecraft/item/ItemStack;", at = @At("RETURN"))
    private void larpest$restoreUse(World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (!CreativeConfig.enabled()) return;
        if (larpest$preserveUse) {
            CreativeItems.restore((ItemStack) (Object) this, larpest$useCount, larpest$useDamage);
            larpest$preserveUse = false;
        }
    }

    @Inject(method = "useOnBlock(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;IIII)Z", at = @At("HEAD"))
    private void larpest$captureUseOnBlock(PlayerEntity user, World world, int x, int y, int z, int side,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (!CreativeConfig.enabled()) return;
        larpest$preserveUseOnBlock = CreativeItems.keepsMaterials(user);
        if (larpest$preserveUseOnBlock) {
            larpest$useOnBlockCount = ((ItemStack) (Object) this).count;
            larpest$useOnBlockDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "useOnBlock(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;IIII)Z", at = @At("RETURN"))
    private void larpest$restoreUseOnBlock(PlayerEntity user, World world, int x, int y, int z, int side,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (!CreativeConfig.enabled()) return;
        if (larpest$preserveUseOnBlock) {
            CreativeItems.restore((ItemStack) (Object) this, larpest$useOnBlockCount, larpest$useOnBlockDamage);
            larpest$preserveUseOnBlock = false;
        }
    }

    @Inject(method = "postHit(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("HEAD"))
    private void larpest$capturePostHit(LivingEntity target, PlayerEntity attacker, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        larpest$preservePostHit = CreativeItems.keepsMaterials(attacker);
        if (larpest$preservePostHit) {
            larpest$postHitCount = ((ItemStack) (Object) this).count;
            larpest$postHitDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "postHit(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("RETURN"))
    private void larpest$restorePostHit(LivingEntity target, PlayerEntity attacker, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (larpest$preservePostHit) {
            CreativeItems.restore((ItemStack) (Object) this, larpest$postHitCount, larpest$postHitDamage);
            larpest$preservePostHit = false;
        }
    }

    @Inject(method = "postMine(IIIILnet/minecraft/entity/player/PlayerEntity;)V", at = @At("HEAD"))
    private void larpest$capturePostMine(int blockId, int x, int y, int z, PlayerEntity miner, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        larpest$preservePostMine = CreativeItems.keepsMaterials(miner);
        if (larpest$preservePostMine) {
            larpest$postMineCount = ((ItemStack) (Object) this).count;
            larpest$postMineDamage = ((ItemStack) (Object) this).getDamage();
        }
    }

    @Inject(method = "postMine(IIIILnet/minecraft/entity/player/PlayerEntity;)V", at = @At("RETURN"))
    private void larpest$restorePostMine(int blockId, int x, int y, int z, PlayerEntity miner, CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (larpest$preservePostMine) {
            CreativeItems.restore((ItemStack) (Object) this, larpest$postMineCount, larpest$postMineDamage);
            larpest$preservePostMine = false;
        }
    }
}
