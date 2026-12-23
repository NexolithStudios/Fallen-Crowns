package com.nexolith.fallencrowns.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.nexolith.fallencrowns.world.land.Land;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import org.spongepowered.asm.mixin.Mixin;

/** The game checks its own data without any mod, and there are no lands then. */
@Mixin(MultiNoiseBiomeSourceParameterLists.class)
public abstract class VanillaBiomesMixin {

  @WrapMethod(method = "bootstrap")
  private static void fallencrowns$withoutLands(
    BootstrapContext<MultiNoiseBiomeSourceParameterList> context,
    Operation<Void> original
  ) {
    Land.VANILLA_ONLY.set(true);
    try {
      original.call(context);
    } finally {
      Land.VANILLA_ONLY.remove();
    }
  }
}
