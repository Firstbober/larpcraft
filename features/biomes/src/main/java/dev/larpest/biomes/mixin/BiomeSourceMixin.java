package dev.larpest.biomes.mixin;

import dev.larpest.biomes.BiomesConfig;
import dev.larpest.biomes.BiomeOverlay;
import dev.larpest.biomes.BiomeSourceWorld;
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
    private World larpest$world;

    @Inject(method = "<init>(Lnet/minecraft/world/World;)V", at = @At("RETURN"))
    private void larpest$rememberWorld(World world, CallbackInfo ci) {
        if (!BiomesConfig.enabled()) return;
        this.larpest$world = world;
    }

    @Override
    public World larpest$world() {
        return larpest$world;
    }

    @Inject(
        method = "getBiomesInArea([Lnet/minecraft/world/biome/Biome;IIII)[Lnet/minecraft/world/biome/Biome;",
        at = @At("RETURN")
    )
    private void larpest$overlay(Biome[] biomes, int x, int z, int width, int depth, CallbackInfoReturnable<Biome[]> cir) {
        if (!BiomesConfig.enabled()) return;
        BiomeOverlay.overlay(larpest$world, (BiomeSource) (Object) this, cir.getReturnValue(), x, z, width, depth);
    }
}
