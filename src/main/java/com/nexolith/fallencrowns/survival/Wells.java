package com.nexolith.fallencrowns.survival;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** Where water comes from, and whether it's good. */
public final class Wells {

  /** People live here, so somebody looks after the water. */
  private static final TagKey<Structure> CLEAN = TagKey.create(
    Registries.STRUCTURE,
    FallenCrowns.id("clean_water")
  );

  private static final int PAUSE = 16;
  private static final Map<ServerPlayer, Long> LAST_SIP = new WeakHashMap<>();

  /** The water that somebody looks at, or null. */
  @Nullable
  public static BlockPos inFrontOf(Player player) {
    BlockHitResult hit = Item.getPlayerPOVHitResult(
      player.level(),
      player,
      ClipContext.Fluid.ANY
    );
    return hit.getType() == HitResult.Type.BLOCK &&
      player.level().getFluidState(hit.getBlockPos()).is(FluidTags.WATER)
      ? hit.getBlockPos()
      : null;
  }

  public static boolean isClean(ServerLevel level, BlockPos water) {
    return level
      .structureManager()
      .getStructureWithPieceAt(water, CLEAN)
      .isValid();
  }

  /** Can this hero drink out of their hands right now? */
  public static boolean canSip(Player player) {
    return (
      player.isSecondaryUseActive() &&
      player.getMainHandItem().isEmpty() &&
      !player.isSpectator() &&
      SurvivalSettings.THIRST.get() &&
      Survival.of(player).water() < Body.MAX_WATER &&
      inFrontOf(player) != null
    );
  }

  /** Better than nothing. */
  public static void sip(ServerPlayer player) {
    long now = player.level().getGameTime();
    Long last = LAST_SIP.get(player);
    if ((last != null && now - last < PAUSE) || !canSip(player)) return;
    LAST_SIP.put(player, now);
    boolean clean = isClean(player.serverLevel(), inFrontOf(player));
    Survival.drink(player, Drink.water(2, -0.5F, !clean));
    player.swing(InteractionHand.MAIN_HAND, true);
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        ModSounds.SIP.get(),
        SoundSource.PLAYERS,
        1,
        1
      );
  }

  private Wells() {}
}
