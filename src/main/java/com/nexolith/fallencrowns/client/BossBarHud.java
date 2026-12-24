package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.FirstKing;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.entity.RealmMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import org.jetbrains.annotations.Nullable;

/** Bosses of the realms get their own bar, with a stagger bar inside. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class BossBarHud {

  private static final int WIDTH = 240;
  private static final int BAR_WIDTH = 182;

  @SubscribeEvent
  static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
    RealmMob boss = find(event.getBossEvent().getName());
    if (boss == null) return;

    event.setCanceled(true);
    event.setIncrement(44);
    GuiGraphics graphics = event.getGuiGraphics();
    int x = (graphics.guiWidth() - WIDTH) / 2;
    int y = event.getY() - 12;
    String frame = boss.kind().realm.id;
    String fill = frame;
    if (boss instanceof FirstKing king) {
      frame = "crown";
      fill = king.called() == null ? "crown" : king.called().id;
    }
    bar(graphics, "back", x, y + 22, 6, 1);
    bar(
      graphics,
      fill + "_fill",
      x,
      y + 22,
      6,
      event.getBossEvent().getProgress()
    );
    bar(graphics, "stagger_fill", x, y + 26, 2, boss.poiseLost());
    graphics.blitSprite(sprite(frame + "_frame"), x, y, WIDTH, 40);
    graphics.drawCenteredString(
      Minecraft.getInstance().font,
      event.getBossEvent().getName(),
      graphics.guiWidth() / 2,
      y + 35,
      boss.kind().color()
    );
  }

  private static void bar(
    GuiGraphics graphics,
    String name,
    int x,
    int y,
    int height,
    float filled
  ) {
    int width = Math.round(BAR_WIDTH * Math.clamp(filled, 0F, 1F));
    if (width == 0) return;
    graphics.blitSprite(
      sprite(name),
      BAR_WIDTH,
      height,
      0,
      0,
      x + 29,
      y,
      width,
      height
    );
  }

  private static ResourceLocation sprite(String name) {
    return FallenCrowns.id("boss_bar/" + name);
  }

  // A boss bar only knows its name, so look for the boss that goes with it.
  @Nullable
  private static RealmMob find(Component name) {
    for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
      if (
        entity instanceof RealmMob mob &&
        mob.kind().rank != Rank.MOB &&
        mob.getDisplayName().getString().equals(name.getString())
      ) return mob;
    }
    return null;
  }

  private BossBarHud() {}
}
