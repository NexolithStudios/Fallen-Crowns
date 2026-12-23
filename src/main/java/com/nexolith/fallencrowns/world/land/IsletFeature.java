package com.nexolith.fallencrowns.world.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A small island that floats in the air, often with a tree on it. */
public class IsletFeature extends Feature<IsletFeature.Config> {

  public record Config(
    BlockStateProvider top,
    BlockStateProvider body,
    IntProvider radius,
    IntProvider height,
    Optional<Holder<ConfiguredFeature<?, ?>>> plant
  ) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(
      config ->
        config
          .group(
            BlockStateProvider.CODEC.fieldOf("top").forGetter(Config::top),
            BlockStateProvider.CODEC.fieldOf("body").forGetter(Config::body),
            IntProvider.codec(1, 7).fieldOf("radius").forGetter(Config::radius),
            IntProvider.codec(4, 80)
              .fieldOf("height")
              .forGetter(Config::height),
            ConfiguredFeature.CODEC.optionalFieldOf("plant").forGetter(
              Config::plant
            )
          )
          .apply(config, Config::new)
    );
  }

  public IsletFeature() {
    super(Config.CODEC);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    Config config = context.config();
    WorldGenLevel level = context.level();
    RandomSource random = context.random();
    int radius = config.radius.sample(random);
    BlockPos middle = context.origin().above(config.height.sample(random));
    if (middle.getY() + 16 > level.getMaxBuildHeight()) return false;
    float bump = random.nextFloat() * 6;
    for (int x = -radius - 1; x <= radius + 1; x++) {
      for (int z = -radius - 1; z <= radius + 1; z++) {
        double angle = Mth.atan2(z, x);
        double edge = radius * (0.86 + 0.16 * Math.sin(angle * 3 + bump));
        double far = Math.sqrt(x * x + z * z) / (edge + 0.3);
        if (far > 1) continue;
        // thin at the edge, with roots of rock hanging from the middle
        int deep = (int) (radius * 1.5 * (1 - far * far) + random.nextInt(2));
        for (int y = 0; y <= deep; y++) {
          BlockPos pos = middle.offset(x, -y, z);
          if (!level.isEmptyBlock(pos)) continue;
          level.setBlock(
            pos,
            (y == 0 ? config.top : config.body).getState(random, pos),
            Block.UPDATE_CLIENTS
          );
        }
      }
    }
    config.plant.ifPresent(plant ->
      plant
        .value()
        .place(level, context.chunkGenerator(), random, middle.above())
    );
    return true;
  }
}
