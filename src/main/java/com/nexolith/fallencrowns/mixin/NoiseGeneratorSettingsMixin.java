package com.nexolith.fallencrowns.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nexolith.fallencrowns.world.land.LandSurface;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Gives the eight lands their own ground. */
@Mixin(NoiseGeneratorSettings.class)
public abstract class NoiseGeneratorSettingsMixin {

  @Shadow
  @Final
  private BlockState defaultBlock;

  @Unique
  private SurfaceRules.RuleSource fallencrowns$surface;

  @ModifyReturnValue(method = "surfaceRule", at = @At("RETURN"))
  private SurfaceRules.RuleSource fallencrowns$addLands(
    SurfaceRules.RuleSource rules
  ) {
    if (!defaultBlock.is(Blocks.STONE)) return rules;
    if (fallencrowns$surface == null) {
      fallencrowns$surface = LandSurface.with(rules);
    }
    return fallencrowns$surface;
  }
}
