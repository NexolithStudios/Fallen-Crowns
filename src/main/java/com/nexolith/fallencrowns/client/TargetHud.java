package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.entity.RealmMob;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** How close the mob you look at is to staggering, and if you are hunted. */
public final class TargetHud {

  private static final ResourceLocation FRAME = FallenCrowns.id(
    "hud/mob_stagger_frame"
  );
  private static final ResourceLocation FILL = FallenCrowns.id(
    "hud/mob_stagger_fill"
  );
  private static final ResourceLocation HUNTED = FallenCrowns.id(
    "hud/hunted_marker"
  );

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.options.hideGui) return;

    int middle = graphics.guiWidth() / 2;
    if (
      mc.player.hasEffect(ModEffects.HUNTED) && mc.player.tickCount % 20 < 14
    ) {
      graphics.blitSprite(
        HUNTED,
        middle - 5,
        graphics.guiHeight() / 2 - 34,
        10,
        18
      );
    }
    if (
      mc.crosshairPickEntity instanceof RealmMob mob &&
      mob.kind().rank == Rank.MOB &&
      mob.poiseLost() > 0
    ) {
      int y = graphics.guiHeight() / 2 + 28;
      graphics.blitSprite(FRAME, middle - 28, y, 56, 11);
      graphics.blitSprite(
        FILL,
        40,
        3,
        0,
        0,
        middle - 20,
        y + 4,
        Math.round(40 * Math.min(1, mob.poiseLost())),
        3
      );
    }
  }

  private TargetHud() {}
}
