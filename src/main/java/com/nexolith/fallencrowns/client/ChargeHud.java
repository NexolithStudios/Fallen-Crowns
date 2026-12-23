package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Move;
import com.nexolith.fallencrowns.combat.Swing;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Fills up under the crosshair while a move is charging. */
public final class ChargeHud {

  private static final ResourceLocation FRAME = FallenCrowns.id(
    "hud/weapon_charge_frame"
  );
  private static final ResourceLocation FILL = FallenCrowns.id(
    "hud/weapon_charge_fill"
  );
  private static final ResourceLocation FULL = FallenCrowns.id(
    "hud/weapon_charge_full"
  );

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.options.hideGui) return;
    Move active = Swing.active(mc.player);
    if (!active.isCharge()) return;

    int x = graphics.guiWidth() / 2 - 38;
    int y = graphics.guiHeight() / 2 + 14;
    int filled = Math.min(60, (60 * Swing.age(mc.player)) / active.next);
    graphics.blitSprite(FRAME, x, y, 76, 12);
    graphics.blitSprite(
      filled == 60 ? FULL : FILL,
      60,
      4,
      0,
      0,
      x + 8,
      y + 4,
      filled,
      4
    );
  }

  private ChargeHud() {}
}
