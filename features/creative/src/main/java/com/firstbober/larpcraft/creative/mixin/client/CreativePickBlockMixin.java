package com.firstbober.larpcraft.creative.mixin.client;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.creative.CreativeConfig;
import com.firstbober.larpcraft.creative.CreativePackets;
import com.firstbober.larpcraft.creative.CreativeRules;
import com.firstbober.larpcraft.creative.PickBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uses mode-aware pick-block locally and sends only a block position to the remote authority. */
@Mixin(Minecraft.class)
abstract class CreativePickBlockMixin {
    @Inject(method = "handlePickBlock", at = @At("HEAD"), cancellable = true)
    private void larpcraft$pickBlock(CallbackInfo ci) {
        if (!CreativeConfig.enabled()) return;
        Minecraft minecraft = (Minecraft)(Object)this;
        ClientPlayerEntity player = minecraft.player;
        HitResult target = minecraft.crosshairTarget;
        World world = minecraft.world;
        if (player != null && world != null && target != null && target.type == HitResultType.BLOCK
            && isWithinReach(player, target, Abilities.get(player).instabuild() ? CreativeRules.CREATIVE_REACH : 4.5D)) {
            int x = target.blockX;
            int y = target.blockY;
            int z = target.blockZ;
            int itemId = PickBlock.targetItem(player, world, x, y, z);
            PickBlock.pick(player, itemId, world.getBlockMeta(x, y, z));
            if (world.isRemote) CreativePackets.sendPickBlock(x, y, z);
        }
        ci.cancel();
    }

    @Unique
    private static boolean isWithinReach(ClientPlayerEntity player, HitResult target, double reach) {
        double dx = target.blockX + 0.5D - player.x;
        double dy = target.blockY + 0.5D - player.y;
        double dz = target.blockZ + 0.5D - player.z;
        return dx * dx + dy * dy + dz * dz <= reach * reach;
    }
}
