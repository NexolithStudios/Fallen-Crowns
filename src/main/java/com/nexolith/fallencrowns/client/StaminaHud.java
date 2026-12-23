package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Stamina;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Sits above the food bar and hides while stamina is full. */
public final class StaminaHud {

  private static final ResourceLocation FRAME = FallenCrowns.id(
    "hud/stamina_frame"
  );
  private static final ResourceLocation FILL = FallenCrowns.id(
    "hud/stamina_fill"
  );

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (
      mc.player == null || mc.options.hideGui || mc.player.isSpectator()
    ) return;

    float stamina = Stamina.get(mc.player);
    float max = Stamina.max(mc.player);
    if (stamina >= max) return;

    int x = graphics.guiWidth() / 2 + 2;
    int y = graphics.guiHeight() - mc.gui.rightHeight - 4;
    int filled = Math.round((81 * stamina) / max);
    graphics.blitSprite(FRAME, x, y, 97, 13);
    graphics.blitSprite(FILL, 81, 5, 0, 0, x + 8, y + 4, filled, 5);
    mc.gui.rightHeight += 14;
  }

  private StaminaHud() {}
}
