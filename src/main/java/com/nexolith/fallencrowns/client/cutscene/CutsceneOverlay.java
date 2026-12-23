package com.nexolith.fallencrowns.client.cutscene;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.cutscene.Film.Cue;
import com.nexolith.fallencrowns.entity.RealmMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Black bars, the boss's name and fades. Replaces the whole HUD. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
final class CutsceneOverlay {

  private static final double BAR_SECONDS = 0.5;

  @SubscribeEvent
  static void onRender(RenderGuiEvent.Pre event) {
    if (CutsceneClient.show == null) return;
    event.setCanceled(true);
    GuiGraphics graphics = event.getGuiGraphics();
    float partialTick = event
      .getPartialTick()
      .getGameTimeDeltaPartialTick(false);
    double time = CutsceneClient.time(partialTick);
    for (Cue cue : CutsceneClient.show.film().cues()) {
      if (time < cue.at() || time > cue.until()) continue;
      double done = (time - cue.at()) / (cue.until() - cue.at());
      switch (cue.action()) {
        case "fade_in" -> fill(graphics, 0x000000, 1 - done);
        case "fade_out" -> fill(graphics, 0x000000, done);
        case "flash" -> fill(graphics, 0xFFFFFF, (1 - done) * cue.size());
        default -> {
        }
      }
    }
    bars(graphics, time);
    for (Cue cue : CutsceneClient.show.film().cues()) {
      if (cue.action().equals("title") && time >= cue.at()) {
        title(graphics, cue, time);
      }
    }
    skipHint(graphics, time, partialTick);
  }

  private static void fill(GuiGraphics graphics, int color, double alpha) {
    int a = (int) (Mth.clamp(alpha, 0, 1) * 255);
    if (a < 4) return;
    graphics.fill(
      0,
      0,
      graphics.guiWidth(),
      graphics.guiHeight(),
      (a << 24) | color
    );
  }

  private static int barHeight(GuiGraphics graphics, double time) {
    double length = CutsceneClient.show.film().length();
    double in = Mth.smoothstep(Mth.clamp(time / BAR_SECONDS, 0, 1));
    double out = Mth.smoothstep(Mth.clamp((length - time) / BAR_SECONDS, 0, 1));
    return (int) Math.round(graphics.guiHeight() * 0.115 * Math.min(in, out));
  }

  private static void bars(GuiGraphics graphics, double time) {
    int height = barHeight(graphics, time);
    int width = graphics.guiWidth();
    int bottom = graphics.guiHeight();
    graphics.fill(0, 0, width, height, 0xFF000000);
    graphics.fill(0, bottom - height, width, bottom, 0xFF000000);
  }

  // The letters slowly drift apart while the name is shown.
  private static void title(GuiGraphics graphics, Cue cue, double time) {
    RealmMob boss = CutsceneClient.boss();
    double shown = time - cue.at();
    double left = cue.until() - time;
    if (boss == null || left <= 0) return;
    double alpha = Math.min(1, Math.min(shown / 0.5, left / 0.5));
    int a = (int) (alpha * 255);
    if (a < 4) return;

    Font font = Minecraft.getInstance().font;
    String name = boss.kind().id;
    Component line = Component.translatable(
      "title.fallencrowns." +
        name +
        (CutsceneClient.show.victory() ? ".defeat" : "")
    );
    int color = boss.kind().realm.color;
    int middle = graphics.guiWidth() / 2;
    int y = (int) (graphics.guiHeight() * 0.68);
    float scale = Math.min(3, graphics.guiWidth() / 160F);
    String letters = Component.translatable("entity.fallencrowns." + name)
      .getString()
      .toUpperCase(java.util.Locale.ROOT);
    float gap = 1 + (float) shown * 0.35F;
    float width = 0;
    for (char letter : letters.toCharArray()) {
      width += font.width(String.valueOf(letter)) + gap;
    }
    scale = Math.min(scale, (graphics.guiWidth() * 0.86F) / width);

    var pose = graphics.pose();
    pose.pushPose();
    pose.translate(middle, y, 0);
    pose.scale(scale, scale, 1);
    float x = -(width - gap) / 2;
    for (char letter : letters.toCharArray()) {
      String text = String.valueOf(letter);
      pose.pushPose();
      pose.translate(x, 0, 0);
      graphics.drawString(font, text, 0, 0, (a << 24) | color, true);
      pose.popPose();
      x += font.width(text) + gap;
    }
    pose.popPose();

    int half = (int) (((width * scale) / 2) * Math.min(1, shown / 0.7));
    int lineY = y + (int) (11 * scale);
    graphics.fill(
      middle - half,
      lineY,
      middle + half,
      lineY + 1,
      (a << 24) | color
    );
    // Minecraft draws text without a hint of transparency when it is below 4.
    int lineA = (int) (a * Mth.clamp((shown - 0.4) / 0.5, 0, 1));
    if (lineA < 4) return;
    graphics.drawCenteredString(
      font,
      line,
      middle,
      lineY + 6,
      (lineA << 24) | 0xE8E4DA
    );
  }

  private static void skipHint(
    GuiGraphics graphics,
    double time,
    float partialTick
  ) {
    int height = barHeight(graphics, time);
    if (time < 1 || height < 14) return;
    Font font = Minecraft.getInstance().font;
    Component text = Component.translatable(
      "cutscene.fallencrowns.skip",
      Minecraft.getInstance().options.keyJump.getTranslatedKeyMessage()
    );
    int x = graphics.guiWidth() - font.width(text) - 10;
    int y = graphics.guiHeight() - height / 2 - 4;
    boolean held = CutsceneClient.skipping > 0;
    graphics.drawString(
      font,
      text,
      x,
      y,
      held ? 0xFFFFFFFF : 0x90FFFFFF,
      false
    );
    if (!held) return;
    float part = Math.min(
      1,
      (CutsceneClient.skipping + partialTick) / CutsceneClient.SKIP_TICKS
    );
    graphics.fill(
      x,
      y + 10,
      x + (int) (font.width(text) * part),
      y + 11,
      0xFFFFFFFF
    );
  }

  private CutsceneOverlay() {}
}
