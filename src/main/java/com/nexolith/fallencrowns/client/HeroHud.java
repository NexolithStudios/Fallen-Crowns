package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.client.screen.SkillScreen;
import com.nexolith.fallencrowns.net.PlacePayload;
import com.nexolith.fallencrowns.skill.Hero;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Tale;
import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Your level in the corner while you earn experience, and big words in the
 * middle for a new level or a new place. All of it waits for films to end.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class HeroHud {

  private static final int SHOWN_TICKS = 90;
  private static final int FADE_TICKS = 12;
  private static final int BANNER_TICKS = 80;
  private static final int BAR = 110;
  private static final int GOLD = 0xFFD76A;

  private static final Queue<Banner> BANNERS = new ArrayDeque<>();

  /** Who the numbers below belong to. A new body starts from zero. */
  private static LocalPlayer known;

  private static Hero before;
  private static float shownXp;
  private static int gained;
  private static int left;
  private static int bannerAge;

  private record Banner(Component title, Component text, SoundEvent sound) {}

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) {
      known = null;
      BANNERS.clear();
      return;
    }
    if (mc.isPaused() || CutsceneClient.isPlaying()) return;

    Hero hero = Heroes.of(mc.player);
    if (known != mc.player) {
      known = mc.player;
      before = hero;
      shownXp = total(hero);
    }
    if (hero != before) compare(hero);
    before = hero;
    shownXp = Mth.lerp(0.18F, shownXp, total(hero));
    if (left > 0 && --left == 0) gained = 0;
    tickBanner(mc.player);
  }

  private static void compare(Hero hero) {
    int more = total(hero) - total(before);
    if (more <= 0) {
      shownXp = total(hero);
      return;
    }
    gained += more;
    left = SHOWN_TICKS;
    if (hero.level() > before.level() && hero.points() > before.points()) {
      BANNERS.add(
        new Banner(
          Component.translatable("gui.fallencrowns.level_up", hero.level()),
          Component.translatable(
            hero.points() == 1
              ? "gui.fallencrowns.level_up.point"
              : "gui.fallencrowns.level_up.points",
            hero.points(),
            Keys.SKILLS.getTranslatedKeyMessage()
          ),
          ModSounds.LEVEL.get()
        )
      );
    }
  }

  /** All experience since level one, so it can slide from level to level. */
  private static int total(Hero hero) {
    int sum = hero.xp();
    for (int level = 1; level < hero.level(); level++) {
      sum += Hero.needed(level);
    }
    return sum;
  }

  public static void discover(PlacePayload payload) {
    BANNERS.add(
      new Banner(
        Component.translatable(payload.name()),
        payload.level() == 0
          ? Component.translatable("gui.fallencrowns.discovered", payload.xp())
          : Component.translatable(
              "gui.fallencrowns.discovered.land",
              payload.xp(),
              payload.level()
            ),
        ModSounds.TOAST.get()
      )
    );
  }

  /** The First King fell, and the castles wake again. */
  public static void newAge(int age) {
    BANNERS.add(
      new Banner(
        Component.translatable("age.fallencrowns." + age),
        Component.translatable("age.fallencrowns.begins"),
        ModSounds.PORTAL.get()
      )
    );
  }

  /** A new chapter of the story. */
  public static void chapter(ResourceLocation id, Tale tale) {
    BANNERS.add(
      new Banner(
        Tale.title(id),
        Component.translatable("gui.fallencrowns.chapter", tale.chapter()),
        ModSounds.CHAPTER.get()
      )
    );
  }

  private static void tickBanner(LocalPlayer player) {
    Banner banner = BANNERS.peek();
    if (banner == null) return;
    if (bannerAge++ == 0) player.playSound(banner.sound(), 1, 1);
    if (bannerAge <= BANNER_TICKS) return;
    BANNERS.poll();
    bannerAge = 0;
  }

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (known == null || mc.options.hideGui || mc.player.isSpectator()) return;
    float partialTick = delta.getGameTimeDeltaPartialTick(false);
    if (left > 0 && !(mc.screen instanceof SkillScreen)) {
      float shown = Math.min(left - partialTick, SHOWN_TICKS - left + 4);
      drawLevel(graphics, mc.font, Mth.clamp(shown / FADE_TICKS, 0, 1));
    }
    Banner banner = BANNERS.peek();
    if (banner != null && bannerAge > 0 && mc.screen == null) {
      drawBanner(graphics, mc.font, banner, bannerAge + partialTick);
    }
  }

  private static void drawLevel(GuiGraphics graphics, Font font, float alpha) {
    int level = 1;
    float xp = shownXp;
    while (level < Hero.MAX_LEVEL && xp >= Hero.needed(level)) {
      xp -= Hero.needed(level++);
    }
    int filled = Math.round((BAR * xp) / Hero.needed(level));
    int color = Math.max(8, Math.round(alpha * 255)) << 24;

    RenderSystem.enableBlend();
    graphics.setColor(1, 1, 1, alpha);
    graphics.blitSprite(FallenCrowns.id("hud/xp_frame"), 24, 12, 126, 12);
    graphics.blitSprite(
      FallenCrowns.id("hud/xp_fill"),
      BAR,
      4,
      0,
      0,
      32,
      16,
      filled,
      4
    );
    graphics.blitSprite(FallenCrowns.id("hud/level_crest"), 5, 5, 26, 26);
    graphics.setColor(1, 1, 1, 1);
    graphics.drawCenteredString(
      font,
      String.valueOf(level),
      18,
      13,
      color | 0xFFFFFF
    );
    graphics.drawString(
      font,
      Component.translatable("gui.fallencrowns.xp", gained),
      34,
      25,
      color | GOLD
    );
  }

  private static void drawBanner(
    GuiGraphics graphics,
    Font font,
    Banner banner,
    float age
  ) {
    float alpha = Mth.clamp(
      Math.min(age, BANNER_TICKS - age) / FADE_TICKS,
      0,
      1
    );
    if (alpha < 0.04F) return; // the font draws almost clear text as solid
    int color = Math.round(alpha * 255) << 24;
    int center = graphics.guiWidth() / 2;
    int y = graphics.guiHeight() / 4;

    graphics.pose().pushPose();
    graphics.pose().translate(center, y, 0);
    graphics.pose().scale(2, 2, 1);
    graphics.drawCenteredString(font, banner.title(), 0, -10, color | GOLD);
    graphics.pose().popPose();
    RenderSystem.enableBlend();
    graphics.setColor(1, 1, 1, alpha);
    graphics.blitSprite(
      FallenCrowns.id("hud/banner"),
      center - 110,
      y + 2,
      220,
      13
    );
    graphics.setColor(1, 1, 1, 1);
    graphics.drawCenteredString(
      font,
      banner.text(),
      center,
      y + 19,
      color | 0xF4EFE2
    );
  }

  private HeroHud() {}
}
