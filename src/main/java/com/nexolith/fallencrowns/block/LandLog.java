package com.nexolith.fallencrowns.block;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** A log that an axe can strip. */
public class LandLog extends RotatedPillarBlock {

  private final Supplier<? extends Block> stripped;

  public LandLog(Supplier<? extends Block> stripped, Properties properties) {
    super(properties);
    this.stripped = stripped;
  }

  @Nullable
  @Override
  public BlockState getToolModifiedState(
    BlockState state,
    UseOnContext context,
    ItemAbility ability,
    boolean simulate
  ) {
    if (ability != ItemAbilities.AXE_STRIP) {
      return super.getToolModifiedState(state, context, ability, simulate);
    }
    return stripped
      .get()
      .defaultBlockState()
      .setValue(AXIS, state.getValue(AXIS));
  }
}
