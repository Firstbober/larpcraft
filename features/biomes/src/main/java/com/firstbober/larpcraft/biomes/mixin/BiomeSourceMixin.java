package com.firstbober.larpcraft.biomes.mixin;

import com.firstbober.larpcraft.biomes.BiomesConfig;
import com.firstbober.larpcraft.biomes.BiomeOverlay;
import com.firstbober.larpcraft.biomes.BiomeSourceWorld;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The only biome injection: once Beta and StationAPI have resolved an area, {@link BiomeOverlay} lays this
 * jar's biomes over it. The source is built from the world, which is where its seed comes from.
 */
@Mixin(BiomeSource.class)
abstract class BiomeSourceMixin implements BiomeSourceWorld {
    @Unique
    private World larpcraft$world;

    @Inject(method = "<init>(Lnet/minecraft/world/World;)V", at = @At("RETURN"))
    private void larpcraft$rememberWorld(World world, CallbackInfo ci) {
        if (!BiomesConfig.enabled()) return;
        this.larpcraft$world = world;
    }

    @Override
    public World larpcraft$world() {
        return larpcraft$world;
    }

    @Inject(
        method = "getBiomesInArea([Lnet/minecraft/world/biome/Biome;IIII)[Lnet/minecraft/world/biome/Biome;",
        at = @At("RETURN")
    )
    private void larpcraft$overlay(Biome[] biomes, int x, int z, int width, int depth, CallbackInfoReturnable<Biome[]> cir) {
        if (!BiomesConfig.enabled()) return;
        BiomeOverlay.overlay(larpcraft$world, (BiomeSource) (Object) this, cir.getReturnValue(), x, z, width, depth);
    }
}
