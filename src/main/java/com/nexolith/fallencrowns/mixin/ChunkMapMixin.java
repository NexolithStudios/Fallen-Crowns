package com.nexolith.fallencrowns.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Minecraft can hang at "Saving world" when a hero leaves while land is let go and needed again: it
 * asks the same chunk forever, in a loop that keeps the chunk from getting ready. Fast dragons make
 * that likely, so a world that closes takes a break when nothing has moved for a while.
 */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {

  @Unique
  private static final int FALLENCROWNS$PATIENCE = 100;

  @Shadow
  @Final
  ServerLevel level;

  @Shadow
  @Final
  private Long2ObjectLinkedOpenHashMap<ChunkHolder> pendingUnloads;

  @ModifyVariable(method = "processUnloads", at = @At("HEAD"), argsOnly = true)
  private BooleanSupplier fallencrowns$takeBreaks(BooleanSupplier hasTime) {
    if (level.getServer().isRunning()) return hasTime;
    int[] waiting = { -1, 0 };
    return () -> {
      int left = pendingUnloads.size();
      waiting[1] = left == waiting[0] ? waiting[1] + 1 : 0;
      waiting[0] = left;
      return waiting[1] < FALLENCROWNS$PATIENCE && hasTime.getAsBoolean();
    };
  }
}
