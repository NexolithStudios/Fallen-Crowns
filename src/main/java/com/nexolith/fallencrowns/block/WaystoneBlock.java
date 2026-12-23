package com.nexolith.fallencrowns.block;

import com.mojang.serialization.MapCodec;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.travel.Waystones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Glows once somebody has touched it. Travelling is in Waystones. */
public class WaystoneBlock extends HorizontalDirectionalBlock {

  public static final BooleanProperty LIT = BlockStateProperties.LIT;

  private static final VoxelShape SHAPE = Shapes.or(
    Block.box(0, 0, 0, 16, 2.5, 16),
    Block.box(2, 2.5, 2, 14, 27, 14)
  );

  public WaystoneBlock(Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(LIT, false));
  }

  @Override
  protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
    return simpleCodec(WaystoneBlock::new);
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    builder.add(FACING, LIT);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction side = context.getHorizontalDirection().getOpposite();
    return defaultBlockState().setValue(FACING, side);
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
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    if (player instanceof ServerPlayer server) Waystones.touch(server, pos);
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  // A named name tag gives it a new name, but only on your own map.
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
    Component name = stack.get(DataComponents.CUSTOM_NAME);
    if (!stack.is(Items.NAME_TAG) || name == null) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    if (
      player instanceof ServerPlayer server &&
      Waystones.rename(server, pos, name)
    ) {
      stack.consume(1, player);
    }
    return ItemInteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  public void animateTick(
    BlockState state,
    Level level,
    BlockPos pos,
    RandomSource random
  ) {
    if (!state.getValue(LIT) || random.nextInt(3) != 0) return;
    level.addParticle(
      ModParticles.of(Realm.TIDE, "rune"),
      pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.2,
      pos.getY() + 0.4 + random.nextDouble() * 1.2,
      pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.2,
      0,
      0.02,
      0
    );
  }
}
