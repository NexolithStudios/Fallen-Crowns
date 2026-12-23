package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.entity.PedestalBlockEntity;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.item.CrownItem;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shows an item. With a crown on it, a crown shard calls that crown's old
 * owner back for another fight.
 */
public class PedestalBlock extends RealmBlock {

  public PedestalBlock(Properties properties) {
    super(properties, Block.box(1, 0, 1, 15, 16, 15), false);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new PedestalBlockEntity(pos, state);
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
      stack.isEmpty() ||
      !(level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal)
    ) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

    if (
      stack.is(ModItems.get("crown_shard")) &&
      pedestal.item().getItem() instanceof CrownItem crown
    ) {
      if (
        level instanceof ServerLevel server &&
        callBack(server, pos, state, crown.realm)
      ) {
        stack.consume(1, player);
      }
      return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    if (!pedestal.item().isEmpty()) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    if (!level.isClientSide) {
      pedestal.setItem(stack.copyWithCount(1));
      stack.consume(1, player);
      level.playSound(
        null,
        pos,
        SoundEvents.ARMOR_EQUIP_GOLD.value(),
        SoundSource.BLOCKS,
        1,
        1
      );
    }
    return ItemInteractionResult.sidedSuccess(level.isClientSide);
  }

  private static boolean callBack(
    ServerLevel level,
    BlockPos pos,
    BlockState state,
    Realm realm
  ) {
    if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
    Direction front = state.getValue(FACING);
    Vec3 at = SpellEntity.ground(
      level,
      pos.relative(front, 6).getBottomCenter().add(0, 1, 0)
    );
    RealmMob boss = ModEntities.mob(realm.boss).create(level);
    if (boss == null) return false;
    boss.moveTo(at.x, at.y, at.z, front.getOpposite().toYRot(), 0);
    boss.finalizeSpawn(
      level,
      level.getCurrentDifficultyAt(pos),
      MobSpawnType.EVENT,
      null
    );
    level.addFreshEntity(boss);
    SpellEntity.show(Spell.SHOCKWAVE, realm, boss, at);
    level.playSound(
      null,
      pos,
      SoundEvents.WITHER_SPAWN,
      SoundSource.HOSTILE,
      1,
      0.8F
    );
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
    if (
      !(level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) ||
      pedestal.item().isEmpty()
    ) return InteractionResult.PASS;
    if (!level.isClientSide) {
      ItemStack item = pedestal.item().copy();
      pedestal.setItem(ItemStack.EMPTY);
      if (!player.getInventory().add(item)) player.drop(item, false);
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
      level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal
    ) {
      Block.popResource(level, pos, pedestal.item());
    }
    super.onRemove(state, level, pos, newState, moved);
  }
}
