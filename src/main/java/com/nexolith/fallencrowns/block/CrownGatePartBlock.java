package com.nexolith.fallencrowns.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The invisible rest of a crown gate: its ring, its steps and its inside. */
public class CrownGatePartBlock extends Block {

  static final IntegerProperty SIDE = IntegerProperty.create(
    "side",
    0,
    CrownGateBlock.SIZE - 1
  );
  static final IntegerProperty HEIGHT = IntegerProperty.create(
    "height",
    0,
    CrownGateBlock.SIZE - 1
  );

  private static final VoxelShape STEP = Block.box(0, 0, 0, 16, 9, 16);
  private static final VoxelShape RING_NORTH = Block.box(0, 0, 3, 16, 16, 13);
  private static final VoxelShape RING_EAST = Block.box(3, 0, 0, 13, 16, 16);

  public CrownGatePartBlock(Properties properties) {
    super(properties);
    registerDefaultState(
      stateDefinition
        .any()
        .setValue(RealmBlock.FACING, Direction.NORTH)
        .setValue(SIDE, 0)
        .setValue(HEIGHT, 0)
    );
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    builder.add(RealmBlock.FACING, SIDE, HEIGHT);
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(
      RealmBlock.FACING,
      rotation.rotate(state.getValue(RealmBlock.FACING))
    );
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return rotate(state, mirror.getRotation(state.getValue(RealmBlock.FACING)));
  }

  private static BlockPos gate(BlockState state, BlockPos pos) {
    return pos
      .below(state.getValue(HEIGHT))
      .relative(
        state.getValue(RealmBlock.FACING).getClockWise(),
        CrownGateBlock.SIZE / 2 - state.getValue(SIDE)
      );
  }

  private static boolean isInside(BlockState state) {
    int side = state.getValue(SIDE);
    int height = state.getValue(HEIGHT);
    int last = CrownGateBlock.SIZE - 1;
    return side > 0 && side < last && height > 0 && height < last;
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
    if (isInside(state)) return Shapes.empty();
    int side = state.getValue(SIDE);
    if (state.getValue(HEIGHT) == 0) {
      return side == 0 || side == CrownGateBlock.SIZE - 1
        ? Shapes.block()
        : STEP;
    }
    return state.getValue(RealmBlock.FACING).getAxis() == Direction.Axis.Z
      ? RING_NORTH
      : RING_EAST;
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
    return CrownGateBlock.use(stack, level, gate(state, pos), player)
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
    return CrownGateBlock.use(ItemStack.EMPTY, level, gate(state, pos), player)
      ? InteractionResult.sidedSuccess(level.isClientSide)
      : InteractionResult.PASS;
  }

  @Override
  protected void entityInside(
    BlockState state,
    Level level,
    BlockPos pos,
    Entity entity
  ) {
    if (isInside(state)) CrownGateBlock.enter(level, gate(state, pos), entity);
  }

  // Breaking one block takes the whole gate down, and it drops itself once.
  @Override
  public BlockState playerWillDestroy(
    Level level,
    BlockPos pos,
    BlockState state,
    Player player
  ) {
    BlockPos gate = gate(state, pos);
    if (
      !level.isClientSide &&
      level.getBlockState(gate).is(ModBlocks.CROWN_GATE.get())
    ) {
      level.destroyBlock(gate, !player.isCreative(), player);
    }
    return super.playerWillDestroy(level, pos, state, player);
  }

  @Override
  public ItemStack getCloneItemStack(
    BlockState state,
    HitResult target,
    LevelReader level,
    BlockPos pos,
    Player player
  ) {
    return new ItemStack(ModBlocks.CROWN_GATE.get());
  }
}
