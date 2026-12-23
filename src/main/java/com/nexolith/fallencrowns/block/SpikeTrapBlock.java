package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.block.entity.ModBlockEntities;
import com.nexolith.fallencrowns.block.entity.SpikeTrapBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A thin plate that lies on the floor. */
public class SpikeTrapBlock extends RealmBlock {

  public SpikeTrapBlock(Properties properties) {
    super(properties, Block.box(0, 0, 0, 16, 2, 16), true);
  }

  @Override
  protected VoxelShape getCollisionShape(
    BlockState state,
    BlockGetter level,
    BlockPos pos,
    CollisionContext context
  ) {
    return Shapes.empty();
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new SpikeTrapBlockEntity(pos, state);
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
      ModBlockEntities.SPIKES.get(),
      SpikeTrapBlockEntity::tick
    );
  }
}
