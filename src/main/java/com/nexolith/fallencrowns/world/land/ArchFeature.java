package com.nexolith.fallencrowns.world.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A bridge of rock that wind and sand have left standing. */
public class ArchFeature extends Feature<ArchFeature.Config> {

  public record Config(
    BlockStateProvider block,
    IntProvider width,
    IntProvider height,
    IntProvider thickness
  ) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(
      config ->
        config
          .group(
            BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
            IntProvider.codec(3, 12).fieldOf("width").forGetter(Config::width),
            IntProvider.codec(3, 30)
              .fieldOf("height")
              .forGetter(Config::height),
            IntProvider.codec(1, 4)
              .fieldOf("thickness")
              .forGetter(Config::thickness)
          )
          .apply(config, Config::new)
    );
  }

  public ArchFeature() {
    super(Config.CODEC);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    Config config = context.config();
    WorldGenLevel level = context.level();
    RandomSource random = context.random();
    double angle = random.nextDouble() * Math.PI;
    int width = config.width.sample(random);
    int height = config.height.sample(random);
    int thick = config.thickness.sample(random);
    BlockPos origin = context.origin();
    int left = ground(level, origin, angle, -width);
    int right = ground(level, origin, angle, width);
    if (Math.abs(left - right) > height / 2) return false;
    int foot = Math.min(left, right) - 3;
    int steps = (width + height) * 3;
    for (int i = 0; i <= steps; i++) {
      double turn = (Math.PI * i) / steps;
      double out = -Math.cos(turn) * width;
      double up = Math.sin(turn) * (height + 3);
      double size = thick * (1.25 - 0.45 * Math.sin(turn)) + 0.3;
      ball(
        level,
        random,
        config,
        origin.getX() + Math.cos(angle) * out,
        foot + up,
        origin.getZ() + Math.sin(angle) * out,
        size
      );
    }
    return true;
  }

  private static int ground(
    WorldGenLevel level,
    BlockPos origin,
    double angle,
    int out
  ) {
    return level.getHeight(
      Heightmap.Types.OCEAN_FLOOR_WG,
      origin.getX() + Mth.floor(Math.cos(angle) * out),
      origin.getZ() + Mth.floor(Math.sin(angle) * out)
    );
  }

  private void ball(
    WorldGenLevel level,
    RandomSource random,
    Config config,
    double x,
    double y,
    double z,
    double size
  ) {
    int reach = Mth.ceil(size);
    BlockPos middle = BlockPos.containing(x, y, z);
    for (BlockPos pos : BlockPos.betweenClosed(
      middle.offset(-reach, -reach, -reach),
      middle.offset(reach, reach, reach)
    )) {
      if (pos.distToCenterSqr(x, y, z) > size * size) continue;
      BlockState there = level.getBlockState(pos);
      if (!there.canBeReplaced()) continue;
      level.setBlock(
        pos,
        config.block.getState(random, pos),
        Block.UPDATE_CLIENTS
      );
    }
  }
}
