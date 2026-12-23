package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.block.entity.ModBlockEntities;
import com.nexolith.fallencrowns.block.entity.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ForgeBlock extends RealmBlock {

  public ForgeBlock(Properties properties) {
    this(properties, Block.box(0, 0, 0, 16, 16, 16));
  }

  ForgeBlock(Properties properties, VoxelShape shape) {
    super(properties, shape, false);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new StationBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
    Level level,
    BlockState state,
    BlockEntityType<T> type
  ) {
    if (level.isClientSide) return null;
    return createTickerHelper(
      type,
      ModBlockEntities.STATION.get(),
      StationBlockEntity::tick
    );
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    if (
      !level.isClientSide &&
      level.getBlockEntity(pos) instanceof StationBlockEntity station
    ) {
      player.openMenu(station, pos);
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  protected void onRemove(
    BlockState state,
    Level level,
    BlockPos pos,
    BlockState newState,
    boolean moved
  ) {
    if (
      !state.is(newState.getBlock()) &&
      level.getBlockEntity(pos) instanceof StationBlockEntity station
    ) {
      station.dropContents();
    }
    super.onRemove(state, level, pos, newState, moved);
  }
}
