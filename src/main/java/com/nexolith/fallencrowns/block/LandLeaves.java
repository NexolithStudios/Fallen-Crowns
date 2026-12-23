package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Leaves that let something fall: petals, golden leaves, embers. */
public class LandLeaves extends LeavesBlock {

  private final String falling;
  private final int rarity;

  public LandLeaves(String falling, int rarity, Properties properties) {
    super(properties);
    this.falling = falling;
    this.rarity = rarity;
  }

  @Override
  public void animateTick(
    BlockState state,
    Level level,
    BlockPos pos,
    RandomSource random
  ) {
    super.animateTick(state, level, pos, random);
    if (random.nextInt(rarity) != 0) return;
    BlockPos below = pos.below();
    BlockState under = level.getBlockState(below);
    if (isFaceFull(under.getCollisionShape(level, below), Direction.UP)) return;
    ParticleUtils.spawnParticleBelow(
      level,
      pos,
      random,
      ModParticles.get(falling)
    );
  }
}
