package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.block.entity.GraveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Only its owner can open it, and nothing can break it. */
public class GraveBlock extends RealmBlock {

  public GraveBlock(Properties properties) {
    super(properties, Block.box(2, 0, 2, 14, 12, 14), false);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new GraveBlockEntity(pos, state);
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
      !(player instanceof ServerPlayer server) ||
      !(level.getBlockEntity(pos) instanceof GraveBlockEntity grave)
    ) return InteractionResult.SUCCESS;

    if (!grave.belongsTo(server)) {
      player.displayClientMessage(
        Component.translatable(
          "message.fallencrowns.grave_owner",
          grave.ownerName()
        ),
        true
      );
      return InteractionResult.CONSUME;
    }
    grave.empty(server);
    level.removeBlock(pos, false);
    level.playSound(
      null,
      pos,
      SoundEvents.SOUL_ESCAPE.value(),
      SoundSource.BLOCKS,
      1,
      1
    );
    return InteractionResult.CONSUME;
  }

  @Override
  public void animateTick(
    BlockState state,
    Level level,
    BlockPos pos,
    RandomSource random
  ) {
    if (random.nextInt(3) != 0) return;
    level.addParticle(
      ParticleTypes.SOUL,
      pos.getX() + random.nextDouble(),
      pos.getY() + 0.8,
      pos.getZ() + random.nextDouble(),
      0,
      0.05,
      0
    );
  }
}
