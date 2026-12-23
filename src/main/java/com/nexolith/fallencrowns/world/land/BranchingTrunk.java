package com.nexolith.fallencrowns.world.land;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

/** A trunk that can lean over, stand on roots and split into branches. */
public class BranchingTrunk extends TrunkPlacer {

  /**
   * rise is how steep the branches are, start where the lowest one grows
   * (0 is the ground, 1 the top), lean how far the top hangs over per block of
   * height. With wind all trees lean to the east.
   */
  public record Shape(
    IntProvider branches,
    IntProvider length,
    float rise,
    float start,
    float lean,
    boolean wind,
    int roots
  ) {
    static final MapCodec<Shape> CODEC = RecordCodecBuilder.mapCodec(shape ->
      shape
        .group(
          IntProvider.codec(0, 12)
            .fieldOf("branches")
            .forGetter(Shape::branches),
          IntProvider.codec(1, 12)
            .fieldOf("branch_length")
            .forGetter(Shape::length),
          Codec.FLOAT.fieldOf("branch_rise").forGetter(Shape::rise),
          Codec.floatRange(0, 1)
            .fieldOf("branch_start")
            .forGetter(Shape::start),
          Codec.FLOAT.optionalFieldOf("lean", 0F).forGetter(Shape::lean),
          Codec.BOOL.optionalFieldOf("wind", false).forGetter(Shape::wind),
          Codec.intRange(0, 6)
            .optionalFieldOf("roots", 0)
            .forGetter(Shape::roots)
        )
        .apply(shape, Shape::new)
    );
  }

  public static final MapCodec<BranchingTrunk> CODEC =
    RecordCodecBuilder.mapCodec(instance ->
      trunkPlacerParts(instance)
        .and(Shape.CODEC.forGetter(trunk -> trunk.shape))
        .apply(instance, BranchingTrunk::new)
    );

  private final Shape shape;

  public BranchingTrunk(int base, int randomA, int randomB, Shape shape) {
    super(base, randomA, randomB);
    this.shape = shape;
  }

  @Override
  protected TrunkPlacerType<?> type() {
    return LandFeatures.BRANCHING_TRUNK.get();
  }

  @Override
  public List<FoliageAttachment> placeTrunk(
    LevelSimulatedReader level,
    BiConsumer<BlockPos, BlockState> setter,
    RandomSource random,
    int height,
    BlockPos pos,
    TreeConfiguration config
  ) {
    ImmutableList.Builder<FoliageAttachment> crowns = ImmutableList.builder();
    setDirtAt(level, setter, random, pos.below(), config);

    double angle = shape.wind
      ? (random.nextDouble() - 0.5) * 0.7
      : random.nextDouble() * Mth.TWO_PI;
    BlockPos last = pos;
    for (int y = 0; y < height; y++) {
      BlockPos next = trunk(pos, angle, y, height);
      // a step to the side leaves no gap
      if (next.getX() != last.getX() || next.getZ() != last.getZ()) {
        log(level, setter, random, last.atY(next.getY()), config, null);
      }
      log(level, setter, random, next, config, null);
      last = next;
    }
    crowns.add(new FoliageAttachment(last.above(), 0, false));

    for (int i = 0; i < shape.roots; i++) {
      double turn = (Mth.TWO_PI * i) / shape.roots + random.nextDouble() * 0.6;
      int x = Mth.floor(Math.cos(turn) * 1.4 + 0.5);
      int z = Mth.floor(Math.sin(turn) * 1.4 + 0.5);
      int top = random.nextInt(2);
      for (int y = top; y > -3; y--) {
        log(level, setter, random, pos.offset(x, y, z), config, null);
      }
    }

    int branches = shape.branches.sample(random);
    double turn = random.nextDouble() * Mth.TWO_PI;
    for (int i = 0; i < branches; i++) {
      double up = shape.start + ((1 - shape.start) * (i + 0.5)) / branches;
      BlockPos from = trunk(pos, angle, (int) (up * (height - 1)), height);
      // the golden angle spreads branches evenly, whatever their number
      double way = turn + i * 2.4 + (random.nextDouble() - 0.5) * 0.5;
      int length = shape.length.sample(random);
      BlockPos end = from;
      for (int step = 1; step <= length; step++) {
        double x = Math.cos(way) * step;
        double z = Math.sin(way) * step;
        BlockPos next = from.offset(
          Mth.floor(x + 0.5),
          Mth.floor(shape.rise * step + 0.5),
          Mth.floor(z + 0.5)
        );
        Direction.Axis axis =
          shape.rise > 1
            ? Direction.Axis.Y
            : Math.abs(x) > Math.abs(z)
              ? Direction.Axis.X
              : Direction.Axis.Z;
        // no log may hang on another by an edge only
        BlockPos beside = new BlockPos(next.getX(), end.getY(), end.getZ());
        log(level, setter, random, beside, config, axis);
        log(level, setter, random, next.atY(end.getY()), config, axis);
        log(level, setter, random, next, config, axis);
        end = next;
      }
      crowns.add(new FoliageAttachment(end.above(), -1, false));
    }
    return crowns.build();
  }

  private BlockPos trunk(BlockPos pos, double angle, int y, int height) {
    double out = (shape.lean * y * y) / height;
    return pos.offset(
      Mth.floor(Math.cos(angle) * out + 0.5),
      y,
      Mth.floor(Math.sin(angle) * out + 0.5)
    );
  }

  private void log(
    LevelSimulatedReader level,
    BiConsumer<BlockPos, BlockState> setter,
    RandomSource random,
    BlockPos pos,
    TreeConfiguration config,
    @Nullable Direction.Axis axis
  ) {
    placeLog(level, setter, random, pos, config, state ->
      axis == null ? state : state.trySetValue(RotatedPillarBlock.AXIS, axis)
    );
  }
}
