package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.block.entity.AltarBlockEntity;
import com.nexolith.fallencrowns.block.entity.ModBlockEntities;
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
import org.jetbrains.annotations.Nullable;

public class AltarBlock extends RealmBlock {

  public AltarBlock(Properties properties) {
    super(properties, Block.box(1, 0, 1, 15, 15, 15), true);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new AltarBlockEntity(pos, state);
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
      ModBlockEntities.ALTAR.get(),
      AltarBlockEntity::tick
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
      level.getBlockEntity(pos) instanceof AltarBlockEntity altar
    ) {
      player.openMenu(altar, pos);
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
      level.getBlockEntity(pos) instanceof AltarBlockEntity altar
    ) {
      altar.dropContents();
    }
    super.onRemove(state, level, pos, newState, moved);
  }
}
