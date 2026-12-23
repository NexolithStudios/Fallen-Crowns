package com.nexolith.fallencrowns.block;

import com.mojang.serialization.MapCodec;
import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.IShearable;

/** Plants of the eight lands. They also grow on ash, sand and pale soil. */
public class LandPlant extends BushBlock implements IShearable {

  static final TagKey<Block> SOIL = TagKey.create(
    Registries.BLOCK,
    FallenCrowns.id("land_soil")
  );
  private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 13, 14);

  public LandPlant(Properties properties) {
    super(properties);
  }

  private static boolean isSoil(BlockState state) {
    return (
      state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(SOIL)
    );
  }

  @Override
  protected MapCodec<? extends BushBlock> codec() {
    return simpleCodec(LandPlant::new);
  }

  @Override
  protected VoxelShape getShape(
    BlockState state,
    BlockGetter level,
    BlockPos pos,
    CollisionContext context
  ) {
    return SHAPE;
  }

  @Override
  protected boolean mayPlaceOn(
    BlockState state,
    BlockGetter level,
    BlockPos pos
  ) {
    return isSoil(state);
  }

  /** A flower. */
  public static class Flower extends FlowerBlock {

    public Flower(
      Holder<MobEffect> effect,
      float seconds,
      Properties properties
    ) {
      super(effect, seconds, properties);
    }

    @Override
    protected boolean mayPlaceOn(
      BlockState state,
      BlockGetter level,
      BlockPos pos
    ) {
      return isSoil(state);
    }
  }

  /** A young tree. */
  public static class Sapling extends SaplingBlock {

    public Sapling(TreeGrower grower, Properties properties) {
      super(grower, properties);
    }

    @Override
    protected boolean mayPlaceOn(
      BlockState state,
      BlockGetter level,
      BlockPos pos
    ) {
      return isSoil(state);
    }
  }

  /** Coral that glows. It lives under water, but survives on land too. */
  public static class Coral
    extends BushBlock
    implements SimpleWaterloggedBlock
  {

    public Coral(Properties properties) {
      super(properties);
      registerDefaultState(
        defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)
      );
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
      return simpleCodec(Coral::new);
    }

    @Override
    protected void createBlockStateDefinition(
      StateDefinition.Builder<Block, BlockState> builder
    ) {
      builder.add(BlockStateProperties.WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(
      BlockState state,
      BlockGetter level,
      BlockPos pos,
      CollisionContext context
    ) {
      return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(
      BlockState state,
      BlockGetter level,
      BlockPos pos
    ) {
      return state.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
      Level level = context.getLevel();
      return defaultBlockState().setValue(
        BlockStateProperties.WATERLOGGED,
        level.getFluidState(context.getClickedPos()).is(FluidTags.WATER)
      );
    }

    @Override
    protected BlockState updateShape(
      BlockState state,
      Direction side,
      BlockState neighbor,
      LevelAccessor level,
      BlockPos pos,
      BlockPos neighborPos
    ) {
      if (state.getValue(BlockStateProperties.WATERLOGGED)) {
        level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
      }
      return super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
      return state.getValue(BlockStateProperties.WATERLOGGED)
        ? Fluids.WATER.getSource(false)
        : super.getFluidState(state);
    }
  }
}
