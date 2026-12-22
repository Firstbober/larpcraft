package com.firstbober.larpcraft.biomes.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.firstbober.larpcraft.biomes.BiomesConfig;
import com.firstbober.larpcraft.biomes.BiomesFeature;
import com.firstbober.larpcraft.biomes.Ravines;
import com.firstbober.larpcraft.biomes.TerrainEdits;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * This jar's two world-generation sites, both inside {@code OverworldChunkGenerator#getChunk} and so both
 * reached by new chunks only ({@code ChunkCache#loadChunk} tries the storage first): the terrain stage, after
 * Beta's surfaces and before its caves, takes rivers, domes, floors and puddles; the carve stage, after the
 * caves and before the height map, takes the ravines. A dome leaves a grass placeholder in the legacy block
 * array, which is swapped for mycelium once StationAPI has built the chunk's states.
 */
@Mixin(OverworldChunkGenerator.class)
abstract class OverworldChunkGeneratorMixin {
    @Shadow
    private World world;

    @Inject(
        method = "getChunk(II)Lnet/minecraft/world/chunk/Chunk;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/gen/chunk/OverworldChunkGenerator;buildSurfaces(II[B[Lnet/minecraft/world/biome/Biome;)V",
            shift = At.Shift.AFTER
        )
    )
    private void larpcraft$terrainEdits(int chunkX, int chunkZ, CallbackInfoReturnable<Chunk> cir, @Local byte[] blocks,
                                       @Share("larpcraft_biomes_mycelium") LocalRef<int[]> mycelium) {
        if (!BiomesConfig.enabled()) return;
        mycelium.set(TerrainEdits.apply(world, chunkX, chunkZ, blocks));
    }

    @Inject(
        method = "getChunk(II)Lnet/minecraft/world/chunk/Chunk;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/gen/carver/Carver;carve(Lnet/minecraft/world/chunk/ChunkSource;Lnet/minecraft/world/World;II[B)V",
            shift = At.Shift.AFTER
        )
    )
    private void larpcraft$ravines(int chunkX, int chunkZ, CallbackInfoReturnable<Chunk> cir, @Local byte[] blocks) {
        if (!BiomesConfig.enabled()) return;
        Ravines.carve(world.getSeed(), chunkX, chunkZ, blocks);
    }

    @Inject(method = "getChunk(II)Lnet/minecraft/world/chunk/Chunk;", at = @At("RETURN"))
    private void larpcraft$installMycelium(CallbackInfoReturnable<Chunk> cir,
                                         @Share("larpcraft_biomes_mycelium") LocalRef<int[]> mycelium) {
        if (!BiomesConfig.enabled()) return;
        int[] placeholders = mycelium.get();
        if (placeholders != null && placeholders.length > 0) {
            TerrainEdits.installMycelium(cir.getReturnValue(), placeholders, BiomesFeature.mycelium.id);
        }
    }
}
