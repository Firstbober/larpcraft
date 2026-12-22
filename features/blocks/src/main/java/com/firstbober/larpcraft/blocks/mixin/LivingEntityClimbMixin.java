package com.firstbober.larpcraft.blocks.mixin;

import com.firstbober.larpcraft.blocks.BlocksConfig;
import com.firstbober.larpcraft.blocks.Climbable;
import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets any {@link Climbable} block be climbed: Beta's check names the ladder block alone. */
@Mixin(LivingEntity.class)
abstract class LivingEntityClimbMixin {
    @Inject(method = "isOnLadder()Z", at = @At("RETURN"), cancellable = true)
    private void larpcraft$climbClimbables(CallbackInfoReturnable<Boolean> cir) {
        if (!BlocksConfig.enabled()) return;
        if (cir.getReturnValueZ()) return;
        LivingEntity self = (LivingEntity) (Object) this;
        Block block = Block.BLOCKS[self.world.getBlockId(
            net.minecraft.util.math.MathHelper.floor(self.x),
            net.minecraft.util.math.MathHelper.floor(self.boundingBox.minY),
            net.minecraft.util.math.MathHelper.floor(self.z))];
        if (block instanceof Climbable) cir.setReturnValue(true);
    }
}
