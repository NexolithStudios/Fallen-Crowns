package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Click to light it or put it out. */
public class BrazierBlock extends DecorBlock {

  private static final BooleanProperty LIT = BlockStateProperties.LIT;

  public BrazierBlock(Properties properties) {
    super(properties, 15, 18, 15);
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
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    boolean lit = !state.getValue(LIT);
    if (!level.isClientSide) {
      level.setBlock(pos, state.setValue(LIT, lit), 3);
      level.playSound(
        null,
        pos,
        lit ? ModSounds.IGNITE.get() : SoundEvents.FIRE_EXTINGUISH,
        SoundSource.BLOCKS,
        0.8F,
        1
      );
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
    level.addParticle(
      random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
      pos.getX() + 0.25 + random.nextDouble() * 0.5,
      pos.getY() + 1.4,
      pos.getZ() + 0.25 + random.nextDouble() * 0.5,
      0,
      0.03,
      0
    );
  }
}
