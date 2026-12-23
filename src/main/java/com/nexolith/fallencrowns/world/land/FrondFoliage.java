package com.nexolith.fallencrowns.world.land;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** The eight drooping leaves of a palm. */
public class FrondFoliage extends FoliagePlacer {

  public static final MapCodec<FrondFoliage> CODEC =
    RecordCodecBuilder.mapCodec(instance ->
      foliagePlacerParts(instance).apply(instance, FrondFoliage::new)
    );

  public FrondFoliage(IntProvider radius, IntProvider offset) {
    super(radius, offset);
  }

  @Override
  protected FoliagePlacerType<?> type() {
    return LandFeatures.FROND_FOLIAGE.get();
  }

  @Override
  protected void createFoliage(
    LevelSimulatedReader level,
    FoliageSetter setter,
    RandomSource random,
    TreeConfiguration config,
    int treeHeight,
    FoliageAttachment attachment,
    int foliageHeight,
    int radius,
    int offset
  ) {
    // Leaves die more than six steps from the wood, so every arm counts them.
    BlockPos top = attachment.pos().above(offset);
    tryPlaceLeaf(level, setter, random, config, top);
    BlockPos heart = top.below();
    for (Direction side : Direction.Plane.HORIZONTAL) {
      BlockPos pos = heart;
      for (int i = 1; i <= radius; i++) {
        pos = pos.relative(side);
        tryPlaceLeaf(level, setter, random, config, pos);
        if (i < radius - 1) continue;
        pos = pos.below();
        tryPlaceLeaf(level, setter, random, config, pos);
      }
      Direction next = side.getClockWise();
      pos = heart;
      for (int i = 1; i < radius - 1; i++) {
        pos = pos.relative(side);
        tryPlaceLeaf(level, setter, random, config, pos);
        pos = pos.relative(next);
        tryPlaceLeaf(level, setter, random, config, pos);
      }
      pos = pos.below();
      tryPlaceLeaf(level, setter, random, config, pos);
      tryPlaceLeaf(level, setter, random, config, pos.relative(side));
    }
  }

  @Override
  public int foliageHeight(
    RandomSource random,
    int treeHeight,
    TreeConfiguration config
  ) {
    return 0;
  }

  @Override
  protected boolean shouldSkipLocation(
    RandomSource random,
    int x,
    int y,
    int z,
    int range,
    boolean large
  ) {
    return false;
  }
}
