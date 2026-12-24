package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.entity.RealmChestBlockEntity;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Castle chests are locked. A lockpick opens them and breaks doing it. */
public class RealmChestBlock extends RealmBlock {

  public final Realm realm;

  public RealmChestBlock(Realm realm, Properties properties) {
    super(properties, Block.box(1, 0, 1, 15, 14, 15), true);
    this.realm = realm;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new RealmChestBlockEntity(pos, state);
  }

  // No breaking in while it is locked.
  @Override
  protected float getDestroyProgress(
    BlockState state,
    Player player,
    BlockGetter level,
    BlockPos pos
  ) {
    return level.getBlockEntity(pos) instanceof RealmChestBlockEntity chest &&
      chest.isLocked()
      ? 0
      : super.getDestroyProgress(state, player, level, pos);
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
    if (
      !(level.getBlockEntity(pos) instanceof RealmChestBlockEntity chest) ||
      !chest.isLocked() ||
      !stack.is(ModItems.get("lockpick"))
    ) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

    if (!level.isClientSide) {
      chest.unlock();
      stack.consume(1, player);
      level.playSound(
        null,
        pos,
        ModSounds.UNLOCK.get(),
        SoundSource.BLOCKS,
        1,
        1
      );
    }
    return ItemInteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    if (level.isClientSide) return InteractionResult.SUCCESS;
    if (level.getBlockEntity(pos) instanceof RealmChestBlockEntity chest) {
      if (chest.isLocked()) {
        player.displayClientMessage(
          Component.translatable("message.fallencrowns.locked"),
          true
        );
        level.playSound(
          null,
          pos,
          SoundEvents.CHEST_LOCKED,
          SoundSource.BLOCKS,
          1,
          1
        );
      } else {
        player.openMenu(chest, buffer -> {
          buffer.writeBlockPos(pos);
          buffer.writeVarInt(realm.ordinal());
        });
      }
    }
    return InteractionResult.CONSUME;
  }

  @Override
  protected void onRemove(
    BlockState state,
    Level level,
    BlockPos pos,
    BlockState newState,
    boolean moved
  ) {
    Containers.dropContentsOnDestroy(state, newState, level, pos);
    super.onRemove(state, level, pos, newState, moved);
  }
}
