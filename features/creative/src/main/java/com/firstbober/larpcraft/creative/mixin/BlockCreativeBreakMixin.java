package com.firstbober.larpcraft.creative.mixin;

import com.firstbober.larpcraft.creative.CreativeBreak;
import com.firstbober.larpcraft.creative.CreativeConfig;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the normal break callback and statistic but skips the one block-drop call for instant-build players. */
@Mixin(Block.class)
abstract class BlockCreativeBreakMixin {
    @Inject(
        method = "afterBreak(Lnet/minecraft/world/World;Lnet/minecraft/entity/player/PlayerEntity;IIII)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;dropStacks(Lnet/minecraft/world/World;IIII)V"),
        cancellable = true
    )
    private void larpcraft$skipCreativeDrops(World world, PlayerEntity player, int x, int y, int z, int meta,
                                           CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        if (CreativeBreak.canBreakInstantly(player)) ci.cancel();
    }
}
