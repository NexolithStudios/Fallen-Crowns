package com.nexolith.fallencrowns.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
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

/** Banners and sconces: hang on the wall you click. */
public class WallDecorBlock extends HorizontalDirectionalBlock {

  private final Map<Direction, VoxelShape> shapes = new EnumMap<>(
    Direction.class
  );

  public WallDecorBlock(
    Properties properties,
    int width,
    int height,
    int depth,
    int bottom
  ) {
    super(properties);
    double left = 8 - width / 2.0;
    double right = 8 + width / 2.0;
    double top = Math.min(16, bottom + height);
    shapes.put(
      Direction.NORTH,
      Block.box(left, bottom, 16 - depth, right, top, 16)
    );
    shapes.put(Direction.SOUTH, Block.box(left, bottom, 0, right, top, depth));
    shapes.put(
      Direction.WEST,
      Block.box(16 - depth, bottom, left, 16, top, right)
    );
    shapes.put(Direction.EAST, Block.box(0, bottom, left, depth, top, right));
    registerDefaultState(
      stateDefinition.any().setValue(FACING, Direction.NORTH)
    );
  }

  @Override
  protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
    return simpleCodec(properties -> this);
  }

  @Nullable
  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction face = context.getClickedFace();
    return defaultBlockState().setValue(
      FACING,
      face.getAxis().isHorizontal()
        ? face
        : context.getHorizontalDirection().getOpposite()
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
    return shapes.get(state.getValue(FACING));
  }
}
