package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.net.GoalPayload;
import com.nexolith.fallencrowns.story.Goal;
import com.nexolith.fallencrowns.story.Journal.Progress;
import com.nexolith.fallencrowns.story.Step;
import com.nexolith.fallencrowns.story.Tale;
import com.nexolith.fallencrowns.story.Tales;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** What to do next, and an arrow that shows the way. */
public final class TrackerHud {

  private static final int WIDTH = 118;
  private static final int MARGIN = 6;
  private static final int TOP = 62; // below the effects
  private static final int LINE = 10;
  private static final int ARROW = 15;
  private static final int NEAR = 24;
  private static final int GOLD = 0xFFD76A;
  private static final int WHITE = 0xF4EFE2;
  private static final int GREY = 0xB9B2C9;

  private static GoalPayload goal = GoalPayload.NONE;

  static void update(GoalPayload payload) {
    goal = payload;
  }

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    LocalPlayer player = mc.player;
    if (
      player == null ||
      mc.options.hideGui ||
      mc.getDebugOverlay().showDebugScreen() ||
      player.isSpectator() ||
      CutsceneClient.isPlaying() ||
      !ClientSettings.TRACKER.get()
    ) return;
    ResourceLocation tale = Tales.of(player).tracked().orElse(null);
    if (tale == null) return;
    Step step = Tales.step(player, tale);
    if (step == null) return;

    Font font = mc.font;
    int x = graphics.guiWidth() - WIDTH - MARGIN;
    int y = TOP;
    List<FormattedCharSequence> lines = new ArrayList<>(
      font.split(Tale.title(tale), WIDTH)
    );
    int titles = lines.size();
    lines.addAll(font.split(text(player, tale, step), WIDTH));
    int height = lines.size() * LINE + (hasWay(player) ? ARROW + 1 : 0);
    graphics.fillGradient(
      x - 6,
      y - 4,
      x + WIDTH + MARGIN,
      y + height + 2,
      0x70100C18,
      0x30100C18
    );
    graphics.fill(x - 6, y - 4, x - 5, y + height + 2, 0xC0D9A441);
    for (int i = 0; i < lines.size(); i++) {
      graphics.drawString(font, lines.get(i), x, y, i < titles ? GOLD : WHITE);
      y += LINE;
    }
    if (hasWay(player)) {
      drawWay(
        graphics,
        font,
        player,
        x,
        y + 1,
        delta.getGameTimeDeltaPartialTick(false)
      );
    }
  }

  private static Component text(
    LocalPlayer player,
    ResourceLocation tale,
    Step step
  ) {
    Progress progress = Tales.of(player).active().get(tale);
    Component goal = Tale.goal(tale, progress.step());
    if (step.count() == 1) return goal;
    int count =
      step.goal() == Goal.BRING
        ? player.getInventory().countItem(Tales.item(step))
        : progress.count();
    return Component.translatable(
      "gui.fallencrowns.journal.count",
      goal,
      Math.min(count, step.count()),
      step.count()
    );
  }

  private static boolean hasWay(LocalPlayer player) {
    if (goal.searching()) return true;
    return goal
      .spot()
      .filter(spot -> !isHere(player, spot))
      .isPresent();
  }

  private static boolean isHere(LocalPlayer player, GlobalPos spot) {
    return (
      spot.dimension() == player.level().dimension() &&
      distance(player, spot) < NEAR
    );
  }

  private static double distance(LocalPlayer player, GlobalPos spot) {
    return Math.hypot(
      spot.pos().getX() - player.getX(),
      spot.pos().getZ() - player.getZ()
    );
  }

  private static void drawWay(
    GuiGraphics graphics,
    Font font,
    LocalPlayer player,
    int x,
    int y,
    float partialTick
  ) {
    if (goal.searching()) {
      graphics.drawString(font, text("searching"), x, y + 4, GREY);
      return;
    }
    GlobalPos spot = goal.spot().orElseThrow();
    if (spot.dimension() != player.level().dimension()) {
      Component other = Component.translatable(
        spot.dimension().location().toLanguageKey("dimension")
      );
      graphics.drawString(font, text("elsewhere", other), x, y + 4, GREY);
      return;
    }
    double way = Math.toDegrees(
      Math.atan2(
        player.getX() - spot.pos().getX() - 0.5,
        spot.pos().getZ() + 0.5 - player.getZ()
      )
    );
    float turn = (float) way - player.getViewYRot(partialTick);
    graphics.pose().pushPose();
    graphics.pose().translate(x + ARROW / 2F, y + ARROW / 2F, 0);
    graphics.pose().mulPose(Axis.ZP.rotationDegrees(Mth.wrapDegrees(turn)));
    graphics.pose().translate(-ARROW / 2F, -ARROW / 2F, 0);
    RenderSystem.enableBlend();
    graphics.blitSprite(
      FallenCrowns.id("hud/tracker_arrow"),
      0,
      0,
      ARROW,
      ARROW
    );
    graphics.pose().popPose();
    graphics.drawString(
      font,
      text("distance", (int) distance(player, spot)),
      x + ARROW + 4,
      y + 4,
      GREY
    );
  }

  private static Component text(String key, Object... more) {
    return Component.translatable("gui.fallencrowns.tracker." + key, more);
  }

  private TrackerHud() {}
}
