package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.entity.CrownGateBlockEntity;
import com.nexolith.fallencrowns.item.CrownItem;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A ring, five wide and five high, with a place for each of the eight crowns.
 * All of them together open the way to the First King.
 */
public class CrownGateBlock extends RealmBlock implements Portal {

  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
  static final int SIZE = 5;

  /** How long the crowns shine before the way is open. */
  private static final int OPENING_TICKS = 64;

  public CrownGateBlock(Properties properties) {
    super(properties, Block.box(0, 0, 0, 16, 9, 16), true);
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
    return new CrownGateBlockEntity(pos, state);
  }

  // ---- its other 24 blocks ----

  static BlockPos part(BlockPos gate, Direction facing, int side, int height) {
    return gate.relative(facing.getClockWise(), side - SIZE / 2).above(height);
  }

  static boolean isMain(int side, int height) {
    return side == SIZE / 2 && height == 0;
  }

  @Nullable
  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = super.getStateForPlacement(context);
    Level level = context.getLevel();
    for (int side = 0; side < SIZE; side++) {
      for (int height = 0; height < SIZE; height++) {
        BlockPos at = part(
          context.getClickedPos(),
          state.getValue(FACING),
          side,
          height
        );
        if (
          level.isInWorldBounds(at) &&
          level.getBlockState(at).canBeReplaced(context)
        ) continue;
        if (context.getPlayer() instanceof ServerPlayer player) {
          tell(player, "room", SIZE);
        }
        return null;
      }
    }
    return state;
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
    for (int side = 0; side < SIZE; side++) {
      for (int height = 0; height < SIZE; height++) {
        if (isMain(side, height)) continue;
        level.setBlock(
          part(pos, state.getValue(FACING), side, height),
          ModBlocks.CROWN_GATE_PART.get()
            .defaultBlockState()
            .setValue(FACING, state.getValue(FACING))
            .setValue(CrownGatePartBlock.SIDE, side)
            .setValue(CrownGatePartBlock.HEIGHT, height),
          3
        );
      }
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
      if (level.getBlockEntity(pos) instanceof CrownGateBlockEntity gate) {
        Containers.dropContents(level, pos, gate.crowns());
      }
      for (int side = 0; side < SIZE; side++) {
        for (int height = 0; height < SIZE; height++) {
          BlockPos at = part(pos, state.getValue(FACING), side, height);
          if (level.getBlockState(at).is(ModBlocks.CROWN_GATE_PART.get())) {
            level.removeBlock(at, false);
          }
        }
      }
    }
    super.onRemove(state, level, pos, newState, moved);
  }

  // ---- the crowns ----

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
    return use(stack, level, pos, player)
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
    return use(ItemStack.EMPTY, level, pos, player)
      ? InteractionResult.sidedSuccess(level.isClientSide)
      : InteractionResult.PASS;
  }

  /** Also called by the gate's other blocks. */
  static boolean use(
    ItemStack stack,
    Level level,
    BlockPos pos,
    Player player
  ) {
    BlockState state = level.getBlockState(pos);
    if (
      Crownfall.isHere(level) ||
      !(level.getBlockEntity(pos) instanceof CrownGateBlockEntity gate) ||
      gate.isOpening()
    ) return false;
    if (stack.getItem() instanceof CrownItem crown) {
      if (!gate.crown(crown.realm).isEmpty()) return false;
      if (level instanceof ServerLevel server) {
        gate.setCrown(crown.realm, stack.copyWithCount(1));
        stack.consume(1, player);
        chime(server, pos, gate.count());
        if (gate.isComplete()) awaken(server, pos, state, gate);
      }
      return true;
    }
    if (!stack.isEmpty()) return false;
    if (player instanceof ServerPlayer hero) {
      if (hero.isShiftKeyDown()) takeBack(hero, pos, state, gate);
      else if (!gate.isComplete()) tell(hero, "missing", missing(gate));
    }
    return true;
  }

  private static void awaken(
    ServerLevel level,
    BlockPos pos,
    BlockState state,
    CrownGateBlockEntity gate
  ) {
    gate.open();
    level.scheduleTick(pos, state.getBlock(), OPENING_TICKS);
    level.playSound(
      null,
      pos,
      ModSounds.ALTAR_START.get(),
      SoundSource.BLOCKS,
      2,
      0.8F
    );
  }

  @Override
  protected void tick(
    BlockState state,
    ServerLevel level,
    BlockPos pos,
    RandomSource random
  ) {
    if (
      !(level.getBlockEntity(pos) instanceof CrownGateBlockEntity gate) ||
      !gate.isComplete()
    ) return;
    gate.opened();
    level.setBlock(pos, state.setValue(OPEN, true), 3);
    level.playSound(
      null,
      pos,
      ModSounds.PORTAL.get(),
      SoundSource.BLOCKS,
      1,
      1
    );
  }

  private static void takeBack(
    ServerPlayer hero,
    BlockPos pos,
    BlockState state,
    CrownGateBlockEntity gate
  ) {
    for (Realm realm : Realm.values()) {
      ItemStack crown = gate.crown(realm);
      gate.setCrown(realm, ItemStack.EMPTY);
      if (!hero.getInventory().add(crown)) hero.drop(crown, false);
    }
    if (!state.getValue(OPEN)) return;
    gate.close();
    hero.level().setBlock(pos, state.setValue(OPEN, false), 3);
    hero
      .level()
      .playSound(
        null,
        pos,
        SoundEvents.BEACON_DEACTIVATE,
        SoundSource.BLOCKS,
        2,
        0.6F
      );
  }

  private static Component missing(CrownGateBlockEntity gate) {
    List<Component> names = new ArrayList<>();
    for (Realm realm : Realm.values()) {
      if (gate.crown(realm).isEmpty()) {
        names.add(
          Component.translatable("item.fallencrowns." + realm.crown).withColor(
            realm.color
          )
        );
      }
    }
    if (names.size() > 3) return Component.literal(names.size() + "");
    Component list = names.getFirst();
    for (Component name : names.subList(1, names.size())) {
      list = list.copy().append(", ").append(name);
    }
    return list;
  }

  // Every crown has its own note. The eight of them are the main theme.
  private static void chime(ServerLevel level, BlockPos pos, int crowns) {
    level.playSound(
      null,
      pos,
      ModSounds.LIGHT.get(),
      SoundSource.BLOCKS,
      2,
      ModSounds.note(crowns - 1)
    );
    level.playSound(
      null,
      pos,
      ModSounds.CROWN_SET.get(),
      SoundSource.BLOCKS,
      1,
      1
    );
  }

  private static void tell(ServerPlayer player, String what, Object detail) {
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.crown_gate." + what, detail),
      true
    );
  }

  // ---- walking through ----

  @Override
  protected void entityInside(
    BlockState state,
    Level level,
    BlockPos pos,
    Entity entity
  ) {
    enter(level, pos, entity);
  }

  /** Only heroes on their own feet, and only once they are really in it. */
  static void enter(Level level, BlockPos pos, Entity entity) {
    BlockState state = level.getBlockState(pos);
    if (
      !(entity instanceof ServerPlayer hero) ||
      !state.is(ModBlocks.CROWN_GATE.get()) ||
      !state.getValue(OPEN) ||
      !hero.canUsePortal(false)
    ) return;
    Direction.Axis through = state.getValue(FACING).getAxis();
    double off = hero.position().get(through) - pos.getCenter().get(through);
    if (Math.abs(off) < 0.45) {
      hero.setAsInsidePortal(ModBlocks.CROWN_GATE.get(), pos);
    }
  }

  @Nullable
  @Override
  public DimensionTransition getPortalDestination(
    ServerLevel level,
    Entity entity,
    BlockPos pos
  ) {
    if (!(entity instanceof ServerPlayer hero)) return null;
    return Crownfall.isHere(level)
      ? Crownfall.leave(hero)
      : Crownfall.enter(hero, pos, level.getBlockState(pos).getValue(FACING));
  }
}
