package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Hands out hunts, one at a time. */
public class QuestBoardBlock extends DecorBlock {

  public QuestBoardBlock(Properties properties) {
    super(properties, 16, 26, 5);
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    if (player instanceof ServerPlayer server) Quests.offerHunt(server);
    return InteractionResult.sidedSuccess(level.isClientSide);
  }
}
