package com.nexolith.fallencrowns.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nexolith.fallencrowns.world.land.LandMap;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the eight lands take the place of some ordinary biomes. */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin extends BiomeSource {

  @Unique
  private volatile LandMap fallencrowns$lands;

  @ModifyReturnValue(
    method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
    at = @At("RETURN")
  )
  private Holder<Biome> fallencrowns$swap(
    Holder<Biome> biome,
    int x,
    int y,
    int z,
    Climate.Sampler sampler
  ) {
    LandMap lands = fallencrowns$lands;
    if (lands == null) {
      lands = new LandMap(possibleBiomes());
      fallencrowns$lands = lands;
    }
    return lands.get(biome, x, z, sampler);
  }
}
