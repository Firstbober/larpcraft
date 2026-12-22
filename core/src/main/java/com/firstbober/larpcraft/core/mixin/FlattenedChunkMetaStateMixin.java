package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.block.BlockStates;
import com.firstbober.larpcraft.core.block.MetaBlock;
import net.minecraft.world.chunk.Chunk;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.impl.world.chunk.FlattenedChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Folds Beta metadata into block states at the one lookup every world, chunk cache and client share.
 *
 * <p>{@code FlattenedChunk} is the chunk class every generator, the world manager and the client's chunk cache
 * create, and it overrides {@code Chunk#getBlockState} with its section storage, which returns the block's
 * default state whatever the metadata. Without this a {@link MetaBlock} reports "open" and "connected on every
 * side", so nothing can vary by open bit or connection bit.
 */
@Mixin(FlattenedChunk.class)
abstract class FlattenedChunkMetaStateMixin {
    @Inject(
        method = "getBlockState(III)Lnet/modificationstation/stationapi/api/block/BlockState;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void larpcraft$stateFromMeta(int x, int y, int z, CallbackInfoReturnable<BlockState> ci) {
        if (ci.getReturnValue().getBlock() instanceof MetaBlock metaBlock) {
            ci.setReturnValue(metaBlock.stateFromMeta(((Chunk) (Object) this).getBlockMeta(x, y, z)));
        }
    }
}
