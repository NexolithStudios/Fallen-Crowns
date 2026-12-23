package com.nexolith.fallencrowns.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Furniture and statues: faces the player, with a box as big as its model. */
public class DecorBlock extends HorizontalDirectionalBlock {

  private final VoxelShape alongX;
  private final VoxelShape alongZ;

  public DecorBlock(Properties properties, int width, int height, int depth) {
    super(properties);
    alongZ = box(width, height, depth);
    alongX = box(depth, height, width);
    registerDefaultState(
      stateDefinition.any().setValue(FACING, Direction.NORTH)
    );
  }

  private static VoxelShape box(int x, int y, int z) {
    return Block.box(8 - x / 2.0, 0, 8 - z / 2.0, 8 + x / 2.0, y, 8 + z / 2.0);
  }

  @Override
  protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
    return simpleCodec(properties -> this);
  }

  @Nullable
  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(
      FACING,
      context.getHorizontalDirection().getOpposite()
    );
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    builder.add(FACING);
  }

  @Override
  protected VoxelShape getShape(
    BlockState state,
    BlockGetter level,
    BlockPos pos,
    CollisionContext context
  ) {
    return state.getValue(FACING).getAxis() == Direction.Axis.X
      ? alongX
      : alongZ;
  }
}
