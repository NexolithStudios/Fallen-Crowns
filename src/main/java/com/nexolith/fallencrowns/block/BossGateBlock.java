package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.entity.BossGateBlockEntity;
import com.nexolith.fallencrowns.cutscene.Cutscenes;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Three wide, five tall, opened with the realm's key. Shuts some time after its
 * boss was beaten.
 */
public class BossGateBlock extends RealmBlock {

  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
  static final int HEIGHT = 5;
  private static final int OPEN_TICKS = 6000;

  public BossGateBlock(Properties properties) {
    super(properties, Shapes.block(), true);
    registerDefaultState(defaultBlockState().setValue(OPEN, false));
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    super.createBlockStateDefinition(builder);
    builder.add(OPEN);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new BossGateBlockEntity(pos, state);
  }

  @Override
  protected VoxelShape getCollisionShape(
    BlockState state,
    BlockGetter level,
    BlockPos pos,
    CollisionContext context
  ) {
    return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
  }

  @Override
  public void setPlacedBy(
    Level level,
    BlockPos pos,
    BlockState state,
    @Nullable LivingEntity placer,
    ItemStack stack
  ) {
    super.setPlacedBy(level, pos, state, placer, stack);
    for (BlockPos part : parts(pos, state)) {
      if (level.getBlockState(part).canBeReplaced()) {
        level.setBlock(part, ModBlocks.GATE_PART.get().defaultBlockState(), 3);
      }
    }
  }

  private static Iterable<BlockPos> parts(BlockPos pos, BlockState state) {
    Direction side = state.getValue(FACING).getClockWise();
    return BlockPos.betweenClosed(
      pos.relative(side, -1),
      pos.relative(side, 1).above(HEIGHT - 1)
    );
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
    return use(stack, state, level, pos, player)
      ? ItemInteractionResult.sidedSuccess(level.isClientSide)
      : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
  }

  /** Also called by the gate's other blocks. */
  static boolean use(
    ItemStack stack,
    BlockState state,
    Level level,
    BlockPos pos,
    Player player
  ) {
    if (
      state.getValue(OPEN) ||
      !(level.getBlockEntity(pos) instanceof BossGateBlockEntity gate)
    ) return false;
    Realm realm = gate.realm();
    if (stack.is(ModItems.get(realm.id + "_key"))) {
      if (!level.isClientSide) {
        stack.consume(1, player);
        setOpen(level, pos, state, true);
        gate.triggerAnim("main", "open");
        level.scheduleTick(pos, state.getBlock(), OPEN_TICKS);
        if (level instanceof ServerLevel server) {
          Cutscenes.onGateOpened(server, pos, state.getValue(FACING));
        }
      }
      return true;
    }
    if (!level.isClientSide) {
      player.displayClientMessage(
        Component.translatable(
          "message.fallencrowns.gate",
          Component.translatable("item.fallencrowns." + realm.id + "_key")
        ),
        true
      );
    }
    return true;
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    return use(ItemStack.EMPTY, state, level, pos, player)
      ? InteractionResult.sidedSuccess(level.isClientSide)
      : InteractionResult.PASS;
  }

  private static void setOpen(
    Level level,
    BlockPos pos,
    BlockState state,
    boolean open
  ) {
    level.setBlock(pos, state.setValue(OPEN, open), 3);
    for (BlockPos part : parts(pos, state)) {
      BlockState there = level.getBlockState(part);
      if (there.is(ModBlocks.GATE_PART.get())) {
        level.setBlock(part, there.setValue(OPEN, open), 3);
      }
    }
    level.playSound(
      null,
      pos,
      open ? ModSounds.GATE_OPEN.get() : ModSounds.GATE_CLOSE.get(),
      SoundSource.BLOCKS,
      1,
      1
    );
  }

  /** A new age begins, so somebody needs a key again. */
  public static void shut(ServerLevel level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    if (state.getValue(OPEN)) setOpen(level, pos, state, false);
  }

  // Never shuts on somebody, and never before its boss is beaten.
  @Override
  protected void tick(
    BlockState state,
    ServerLevel level,
    BlockPos pos,
    RandomSource random
  ) {
    if (!state.getValue(OPEN)) return;
    if (
      Cutscenes.bossBehind(level, pos, state.getValue(FACING)).isPresent() ||
      !level
        .getEntitiesOfClass(Player.class, new AABB(pos).inflate(24))
        .isEmpty()
    ) {
      level.scheduleTick(pos, this, 200);
      return;
    }
    setOpen(level, pos, state, false);
    if (level.getBlockEntity(pos) instanceof BossGateBlockEntity gate) {
      gate.triggerAnim("main", "slam");
    }
  }

  @Override
  protected void onRemove(
    BlockState state,
    Level level,
    BlockPos pos,
    BlockState newState,
    boolean moved
  ) {
    if (!state.is(newState.getBlock())) {
      for (BlockPos part : parts(pos, state)) {
        if (level.getBlockState(part).is(ModBlocks.GATE_PART.get())) {
          level.removeBlock(part, false);
        }
      }
    }
    super.onRemove(state, level, pos, newState, moved);
  }
}
