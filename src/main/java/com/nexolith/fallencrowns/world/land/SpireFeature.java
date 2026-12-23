package com.nexolith.fallencrowns.world.land;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A group of leaning spikes out of any block, with crystals growing on them. */
public class SpireFeature extends Feature<SpireFeature.Config> {

  public record Config(
    BlockStateProvider block,
    Optional<BlockState> crystal,
    float crystals,
    IntProvider count,
    IntProvider height,
    IntProvider radius,
    float lean
  ) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(
      config ->
        config
          .group(
            BlockStateProvider.CODEC.fieldOf("block").forGetter(Config::block),
            BlockState.CODEC.optionalFieldOf("crystal").forGetter(
              Config::crystal
            ),
            Codec.floatRange(0, 1)
              .optionalFieldOf("crystals", 0F)
              .forGetter(Config::crystals),
            IntProvider.codec(1, 12).fieldOf("count").forGetter(Config::count),
            IntProvider.codec(1, 40)
              .fieldOf("height")
              .forGetter(Config::height),
            IntProvider.codec(0, 6).fieldOf("radius").forGetter(Config::radius),
            Codec.floatRange(0, 2).fieldOf("lean").forGetter(Config::lean)
          )
          .apply(config, Config::new)
    );
  }

  public SpireFeature() {
    super(Config.CODEC);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    Config config = context.config();
    WorldGenLevel level = context.level();
    RandomSource random = context.random();
    Set<BlockPos> placed = new HashSet<>();
    int count = config.count.sample(random);
    int biggest = config.height.sample(random);
    int thickest = config.radius.sample(random);
    double turn = random.nextDouble() * Mth.TWO_PI;
    for (int i = 0; i < count; i++) {
      // the first one stands in the middle, the others are smaller
      double way = turn + (Mth.TWO_PI * i) / Math.max(1, count - 1);
      double out = i == 0 ? 0 : thickest + 1 + random.nextInt(2);
      int x = context.origin().getX() + Mth.floor(Math.cos(way) * out);
      int z = context.origin().getZ() + Mth.floor(Math.sin(way) * out);
      int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
      BlockPos foot = new BlockPos(x, y, z);
      if (Math.abs(y - context.origin().getY()) > 12 && i > 0) continue;
      if (level.getBlockState(foot.below()).is(Blocks.LAVA)) continue;
      float size = i == 0 ? 1 : 0.35F + random.nextFloat() * 0.35F;
      spike(
        level,
        random,
        config,
        foot,
        Math.max(2, Math.round(biggest * size)),
        thickest * size,
        i == 0 ? random.nextDouble() * Mth.TWO_PI : way,
        placed
      );
    }
    if (config.crystal.isPresent()) {
      for (BlockPos pos : placed) {
        if (random.nextFloat() >= config.crystals) continue;
        Direction side = Direction.getRandom(random);
        BlockPos next = pos.relative(side);
        if (placed.contains(next)) continue;
        BlockState there = level.getBlockState(next);
        if (!there.isAir() && !there.is(Blocks.WATER)) continue;
        BlockState crystal = config.crystal
          .get()
          .trySetValue(BlockStateProperties.FACING, side)
          .trySetValue(
            BlockStateProperties.WATERLOGGED,
            there.is(Blocks.WATER)
          );
        level.setBlock(next, crystal, Block.UPDATE_CLIENTS);
      }
    }
    return !placed.isEmpty();
  }

  private void spike(
    WorldGenLevel level,
    RandomSource random,
    Config config,
    BlockPos foot,
    int height,
    float radius,
    double angle,
    Set<BlockPos> placed
  ) {
    for (int y = -3; y < height; y++) {
      float left = 1 - Math.max(0, y) / (float) height;
      float wide = radius * (float) Math.pow(left, 0.8) + 0.3F;
      double out = config.lean * Math.max(0, y);
      int cx = Mth.floor(Math.cos(angle) * out + 0.5);
      int cz = Mth.floor(Math.sin(angle) * out + 0.5);
      int reach = Mth.ceil(wide);
      for (int x = -reach; x <= reach; x++) {
        for (int z = -reach; z <= reach; z++) {
          if (x * x + z * z > wide * wide) continue;
          BlockPos pos = foot.offset(cx + x, y, cz + z);
          BlockState there = level.getBlockState(pos);
          if (there.hasBlockEntity() || there.is(Blocks.BEDROCK)) continue;
          if (y >= 0 && !there.canBeReplaced() && !there.is(Blocks.SNOW)) {
            continue;
          }
          level.setBlock(
            pos,
            config.block.getState(random, pos),
            Block.UPDATE_CLIENTS
          );
          if (y >= 0) placed.add(pos);
        }
      }
    }
  }
}
