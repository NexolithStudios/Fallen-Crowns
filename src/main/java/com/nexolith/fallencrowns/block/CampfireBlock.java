package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.block.entity.StationBlockEntity;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Cooks meals, heals whoever is close, and sneaking and clicking rests there. */
public class CampfireBlock extends ForgeBlock {

  private static final BooleanProperty LIT = BlockStateProperties.LIT;
  private static final int LIGHTER_TICKS = 6000;

  public CampfireBlock(Properties properties) {
    super(properties, Block.box(1, 0, 1, 15, 7, 15));
    registerDefaultState(defaultBlockState().setValue(LIT, false));
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    super.createBlockStateDefinition(builder);
    builder.add(LIT);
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
      state.getValue(LIT) ||
      !stack.is(Items.FLINT_AND_STEEL) ||
      !(level.getBlockEntity(pos) instanceof StationBlockEntity station)
    ) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

    if (!level.isClientSide) {
      station.light(LIGHTER_TICKS);
      stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
      level.playSound(
        null,
        pos,
        ModSounds.IGNITE.get(),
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
    if (!player.isShiftKeyDown() || !state.getValue(LIT)) {
      return super.useWithoutItem(state, level, pos, player, hit);
    }
    if (player instanceof ServerPlayer server) {
      server.setRespawnPosition(
        level.dimension(),
        server.blockPosition(),
        server.getYRot(),
        true,
        true
      );
      ModNetwork.animate(server, "campfire_sit", 70, false);
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  public void animateTick(
    BlockState state,
    Level level,
    BlockPos pos,
    RandomSource random
  ) {
    if (!state.getValue(LIT)) return;
    double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
    double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
    level.addParticle(ParticleTypes.FLAME, x, pos.getY() + 0.5, z, 0, 0.02, 0);
    level.addParticle(
      ParticleTypes.CAMPFIRE_COSY_SMOKE,
      x,
      pos.getY() + 0.9,
      z,
      0,
      0.05,
      0
    );
    if (random.nextInt(12) == 0) {
      level.playLocalSound(
        pos,
        SoundEvents.CAMPFIRE_CRACKLE,
        SoundSource.BLOCKS,
        0.8F,
        1,
        false
      );
    }
  }
}
