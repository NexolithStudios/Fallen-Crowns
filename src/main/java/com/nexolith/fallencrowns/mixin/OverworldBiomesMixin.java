package com.nexolith.fallencrowns.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import com.nexolith.fallencrowns.world.land.Land;
import java.util.function.Function;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Puts the eight lands on the overworld's list of biomes, so structures and
 * commands know them. No climate is ever this hot: LandMap places them.
 */
@Mixin(
  targets = "net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList$Preset"
)
public abstract class OverworldBiomesMixin {

  @Inject(
    method = "generateOverworldBiomes",
    at = @At(
      value = "INVOKE",
      target = "Lcom/google/common/collect/ImmutableList$Builder;build()Lcom/google/common/collect/ImmutableList;"
    )
  )
  private static <T> void fallencrowns$addLands(
    Function<ResourceKey<Biome>, T> biomes,
    CallbackInfoReturnable<Climate.ParameterList<T>> callback,
    @Local ImmutableList.Builder<Pair<Climate.ParameterPoint, T>> list
  ) {
    if (Land.VANILLA_ONLY.get()) return;
    for (Land land : Land.values()) {
      float hot = 50 + land.ordinal();
      list.add(
        Pair.of(
          Climate.parameters(hot, hot, hot, hot, hot, hot, 0),
          biomes.apply(land.biome)
        )
      );
    }
  }
}
