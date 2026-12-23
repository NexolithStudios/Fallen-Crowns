package com.nexolith.fallencrowns.world.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** A round crown. It can hang down at the edge or be blown to the east. */
public class CrownFoliage extends FoliagePlacer {

  public static final MapCodec<CrownFoliage> CODEC =
    RecordCodecBuilder.mapCodec(instance ->
      foliagePlacerParts(instance)
        .and(
          instance.group(
            Codec.floatRange(0.5F, 8)
              .fieldOf("height")
              .forGetter(crown -> crown.height),
            Codec.floatRange(0, 1)
              .fieldOf("hanging")
              .forGetter(crown -> crown.hanging),
            Codec.floatRange(1, 3)
              .fieldOf("stretch")
              .forGetter(crown -> crown.stretch)
          )
        )
        .apply(instance, CrownFoliage::new)
    );

  private final float height;
  private final float hanging;
  private final float stretch;

  public CrownFoliage(
    IntProvider radius,
    IntProvider offset,
    float height,
    float hanging,
    float stretch
  ) {
    super(radius, offset);
    this.height = height;
    this.hanging = hanging;
    this.stretch = stretch;
  }

  @Override
  protected FoliagePlacerType<?> type() {
    return LandFeatures.CROWN_FOLIAGE.get();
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
    int foliageRadius,
    int offset
  ) {
    int radius = foliageRadius + attachment.radiusOffset();
    if (radius < 1) return;
    float wide = radius * stretch + 0.35F;
    float narrow = radius / Mth.sqrt(stretch) + 0.35F;
    int blown = Math.round((stretch - 1) * radius * 0.7F);
    int down = Mth.ceil(height * 0.6F);
    BlockPos middle = attachment.pos().offset(blown, offset, 0);
    for (int y = -down; y <= height; y++) {
      float tall = y < 0 ? down + 0.35F : height + 0.35F;
      for (int x = -Mth.ceil(wide); x <= Mth.ceil(wide); x++) {
        for (int z = -Mth.ceil(narrow); z <= Mth.ceil(narrow); z++) {
          float far =
            Mth.square(x / wide) +
            Mth.square(z / narrow) +
            Mth.square(y / tall);
          if (far > 1 || (far > 0.78F && random.nextInt(3) == 0)) continue;
          BlockPos pos = middle.offset(x, y, z);
          tryPlaceLeaf(level, setter, random, config, pos);
          if (y == -down + 1 && random.nextFloat() < hanging) {
            for (int i = 1; i < 2 + random.nextInt(3); i++) {
              tryPlaceLeaf(level, setter, random, config, pos.below(i));
            }
          }
        }
      }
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
