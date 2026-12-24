package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.survival.Body;
import com.nexolith.fallencrowns.survival.Survival;
import com.nexolith.fallencrowns.survival.SurvivalSettings;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Ten drops above the food, and a thermometer once it gets interesting. */
public final class SurvivalHud {

  private static final int DROPS = 10;
  private static final int DROP = 9;
  private static final int STEP = 8;

  private static final int THERMOMETER_WIDTH = 11;
  private static final int THERMOMETER_HEIGHT = 28;
  private static final int TUBE = 17; // pixels between -10 and 10
  private static final float SHOWN_FROM = 2;

  private static final ResourceLocation HEAT = FallenCrowns.id(
    "textures/misc/heat.png"
  );

  private static float warmth; // follows the real one, so it never jumps
  private static float shown;

  private static boolean isHidden(Minecraft mc) {
    return (
      mc.player == null ||
      mc.options.hideGui ||
      mc.gameMode == null ||
      !mc.gameMode.canHurtPlayer() ||
      CutsceneClient.isPlaying()
    );
  }

  /** Sits right above the food, or above the hearts of a mount. */
  public static void renderWater(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (isHidden(mc) || !SurvivalSettings.THIRST.get()) return;
    LocalPlayer player = mc.player;
    int water = Survival.of(player).water();
    boolean sick = player.hasEffect(ModEffects.UPSET_STOMACH);
    int right = graphics.guiWidth() / 2 + 91;
    int y = graphics.guiHeight() - mc.gui.rightHeight;
    RenderSystem.enableBlend();
    for (int i = 0; i < DROPS; i++) {
      // The last drops can't sit still.
      int hop =
        water <= 6 && (mc.gui.getGuiTicks() + i * 7) % (water * 3 + 4) == 0
          ? -1
          : 0;
      int x = right - i * STEP - DROP;
      draw(graphics, "empty", x, y + hop);
      String kind = sick ? "sick" : "full";
      if (i * 2 + 1 < water) draw(graphics, kind, x, y + hop);
      else if (i * 2 + 1 == water) draw(graphics, kind + "_half", x, y + hop);
    }
    mc.gui.rightHeight += 10;
  }

  private static void draw(GuiGraphics graphics, String drop, int x, int y) {
    graphics.blitSprite(FallenCrowns.id("hud/water_" + drop), x, y, DROP, DROP);
  }

  /** Next to the hotbar, but only when it isn't just a nice day. */
  public static void renderWarmth(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (isHidden(mc)) {
      shown = 0;
      return;
    }
    float real = Survival.of(mc.player).warmth();
    float ticks = delta.getGameTimeDeltaTicks();
    float before = warmth;
    warmth += (real - warmth) * Math.min(1, ticks * 0.08F);
    shown = Mth.approach(
      shown,
      Math.abs(warmth) >= SHOWN_FROM ? 1 : 0,
      ticks * 0.05F
    );
    if (shown <= 0) return;
    int x = graphics.guiWidth() / 2 + 97;
    int y = graphics.guiHeight() - THERMOMETER_HEIGHT - 24;
    RenderSystem.enableBlend();
    graphics.setColor(1, 1, 1, shown);
    graphics.blitSprite(
      FallenCrowns.id("hud/thermometer"),
      x,
      y,
      THERMOMETER_WIDTH,
      THERMOMETER_HEIGHT
    );
    int height = Math.round((TUBE * (warmth + Body.LIMIT)) / (2 * Body.LIMIT));
    int color = color(warmth);
    int alpha = Math.round(shown * 255) << 24;
    graphics.setColor(1, 1, 1, 1);
    // The bulb, and the column above it.
    graphics.fill(x + 4, y + 22, x + 7, y + 25, alpha | color);
    graphics.fill(x + 3, y + 23, x + 8, y + 24, alpha | color);
    graphics.fill(x + 5, y + 20 - height, x + 6, y + 22, alpha | color);
    float change = real - before;
    if (Math.abs(change) > 0.12F) {
      int bounce = (mc.gui.getGuiTicks() / 6) % 2;
      graphics.blitSprite(
        FallenCrowns.id("hud/" + (change > 0 ? "warmer" : "colder")),
        x + THERMOMETER_WIDTH + 1,
        y + 9 + (change > 0 ? -bounce : bounce),
        5,
        6
      );
    }
  }

  /** Blue, white, orange, red. */
  private static int color(float warmth) {
    float cold = Mth.clamp(-warmth / 8, 0, 1);
    float hot = Mth.clamp(warmth / 8, 0, 1);
    int red = Math.round(Mth.lerp(cold, 236, 70));
    int green = Math.round(Mth.lerp(cold, Mth.lerp(hot, 236, 70), 160));
    int blue = Math.round(Mth.lerp(hot, 236, 40));
    return (red << 16) | (green << 8) | (cold > 0 ? 255 : blue);
  }

  /** The air shimmers at the edges. Cold has the frost of the game itself. */
  public static void renderHeat(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (isHidden(mc) || !mc.options.getCameraType().isFirstPerson()) return;
    float strength = Mth.clamp((warmth - 5) / 4, 0, 1);
    if (strength <= 0) return;
    float time = mc.gui.getGuiTicks() + delta.getGameTimeDeltaPartialTick(true);
    strength *= 0.75F + 0.25F * Mth.sin(time * 0.09F);
    RenderSystem.enableBlend();
    graphics.setColor(1, 1, 1, strength * 0.85F);
    graphics.blit(
      HEAT,
      0,
      0,
      0,
      0,
      graphics.guiWidth(),
      graphics.guiHeight(),
      graphics.guiWidth(),
      graphics.guiHeight()
    );
    graphics.setColor(1, 1, 1, 1);
  }

  /** For the breath in the cold. */
  static boolean isBreathVisible(Player player) {
    return Survival.of(player).isCold();
  }

  private SurvivalHud() {}
}
