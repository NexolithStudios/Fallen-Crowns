package com.nexolith.fallencrowns.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The invisible blocks that make the rest of a boss gate solid. */
public class GatePartBlock extends Block {

  public GatePartBlock(Properties properties) {
    super(properties);
    registerDefaultState(
      stateDefinition.any().setValue(BossGateBlock.OPEN, false)
    );
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    builder.add(BossGateBlock.OPEN);
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.INVISIBLE;
  }

  @Override
  protected VoxelShape getShape(
    BlockState state,
    BlockGetter level,
    BlockPos pos,
    CollisionContext context
  ) {
    return state.getValue(BossGateBlock.OPEN) ? Shapes.empty() : Shapes.block();
  }

  @Override
  protected ItemInteractionResult useItemOn(
    ItemStack stack,
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    InteractionHand hand,
    BlockHitResult hit
  ) {
    BlockPos gate = find(level, pos);
    return gate != null &&
      BossGateBlock.use(stack, level.getBlockState(gate), level, gate, player)
      ? ItemInteractionResult.sidedSuccess(level.isClientSide)
      : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    BlockPos gate = find(level, pos);
    return gate != null &&
      BossGateBlock.use(
        ItemStack.EMPTY,
        level.getBlockState(gate),
        level,
        gate,
        player
      )
      ? InteractionResult.sidedSuccess(level.isClientSide)
      : InteractionResult.PASS;
  }

  @Nullable
  private static BlockPos find(Level level, BlockPos pos) {
    for (BlockPos at : BlockPos.betweenClosed(
      pos.offset(-1, 1 - BossGateBlock.HEIGHT, -1),
      pos.offset(1, 0, 1)
    )) {
      if (level.getBlockState(at).is(ModBlocks.BOSS_GATE.get())) {
        return at.immutable();
      }
    }
    return null;
  }
}
