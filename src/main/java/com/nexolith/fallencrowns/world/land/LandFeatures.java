package com.nexolith.fallencrowns.world.land;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The shapes that trees and rocks of the eight lands are made of. */
public final class LandFeatures {

  private static final DeferredRegister<Feature<?>> FEATURES =
    DeferredRegister.create(Registries.FEATURE, FallenCrowns.MOD_ID);
  private static final DeferredRegister<TrunkPlacerType<?>> TRUNKS =
    DeferredRegister.create(Registries.TRUNK_PLACER_TYPE, FallenCrowns.MOD_ID);
  private static final DeferredRegister<FoliagePlacerType<?>> FOLIAGE =
    DeferredRegister.create(
      Registries.FOLIAGE_PLACER_TYPE,
      FallenCrowns.MOD_ID
    );

  static final DeferredHolder<
    TrunkPlacerType<?>,
    TrunkPlacerType<BranchingTrunk>
  > BRANCHING_TRUNK = TRUNKS.register("branching", () ->
    new TrunkPlacerType<>(BranchingTrunk.CODEC)
  );
  static final DeferredHolder<
    FoliagePlacerType<?>,
    FoliagePlacerType<CrownFoliage>
  > CROWN_FOLIAGE = FOLIAGE.register("crown", () ->
    new FoliagePlacerType<>(CrownFoliage.CODEC)
  );
  static final DeferredHolder<
    FoliagePlacerType<?>,
    FoliagePlacerType<FrondFoliage>
  > FROND_FOLIAGE = FOLIAGE.register("frond", () ->
    new FoliagePlacerType<>(FrondFoliage.CODEC)
  );

  static {
    FEATURES.register("spire", SpireFeature::new);
    FEATURES.register("islet", IsletFeature::new);
    FEATURES.register("arch", ArchFeature::new);
  }

  public static void register(IEventBus modBus) {
    FEATURES.register(modBus);
    TRUNKS.register(modBus);
    FOLIAGE.register(modBus);
  }

  private LandFeatures() {}
}
