package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.mount.Mount;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Name, health, bond and breath of your mount, next to the hotbar. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class MountHud {

  private static final int WIDTH = 118;
  private static final int BAR = 90;
  private static final int MARGIN = 6;
  private static final int GOLD = 0xFFE9B0;
  private static final int HINT_TICKS = 200;

  private static float shownHealth = 1;
  private static float shownBreath = 1;

  // Sixty hearts would fill half the screen.
  @SubscribeEvent
  static void onLayer(RenderGuiLayerEvent.Pre event) {
    if (
      event.getName().equals(VanillaGuiLayers.VEHICLE_HEALTH) &&
      Minecraft.getInstance().player != null &&
      Minecraft.getInstance().player.getVehicle() instanceof Mount
    ) event.setCanceled(true);
  }

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (
      mc.options.hideGui ||
      mc.player == null ||
      CutsceneClient.isPlaying() ||
      !(mc.player.getVehicle() instanceof Mount mount)
    ) return;
    float ease = Math.min(1, delta.getRealtimeDeltaTicks() * 0.25F);
    shownHealth = Mth.lerp(
      ease,
      shownHealth,
      mount.getHealth() / mount.getMaxHealth()
    );
    Font font = mc.font;
    boolean breathes = mount instanceof Dragon;
    int height = breathes ? 40 : 31;
    int left = graphics.guiWidth() - WIDTH - MARGIN;
    int top = graphics.guiHeight() - height - MARGIN;

    RenderSystem.enableBlend();
    graphics.blitSprite(sprite("mount_panel"), left, top, WIDTH, height);
    graphics.blitSprite(sprite("bond_crest"), left + 3, top + 4, 21, 21);
    graphics.drawCenteredString(
      font,
      String.valueOf(mount.bondLevel()),
      left + 14,
      top + 10,
      0xFFFFFF
    );
    Component name = mount.getDisplayName();
    String fits = font.plainSubstrByWidth(name.getString(), BAR);
    graphics.drawString(font, fits, left + 26, top + 5, GOLD);
    bar(graphics, "mount_health", left + 25, top + 16, shownHealth);
    bar(graphics, "mount_bond", left + 25, top + 23, mount.bondProgress());
    if (mount instanceof Dragon dragon) {
      shownBreath = Mth.lerp(ease, shownBreath, dragon.breath());
      bar(graphics, "mount_breath", left + 25, top + 30, shownBreath);
    }
    hints(graphics, mc, mount, top - 4);
  }

  // The first moments on its back: which key does what.
  private static void hints(
    GuiGraphics graphics,
    Minecraft mc,
    Mount mount,
    int bottom
  ) {
    float left = (HINT_TICKS - MountClient.ridingFor()) / 20F;
    int alpha = (int) (255 * Mth.clamp(left, 0, 1));
    if (alpha < 8 || MountClient.ridingFor() == 0) return;
    Component up = mc.options.keyJump.getTranslatedKeyMessage();
    Component down = mc.options.keyShift.getTranslatedKeyMessage();
    Component attack = MountClient.ATTACK.getTranslatedKeyMessage();
    Component home = MountClient.WHISTLE.getTranslatedKeyMessage();
    boolean climbs = mount.kind().flies() || mount.kind().swims();
    List<Component> lines = List.of(
      climbs ? hint("climb", up, down) : hint("jump", up),
      hint(mount instanceof Dragon ? "breathe" : "attack", attack),
      hint("home", down, home)
    );
    for (int i = 0; i < lines.size(); i++) {
      Component line = lines.get(i);
      graphics.drawString(
        mc.font,
        line,
        graphics.guiWidth() - MARGIN - mc.font.width(line),
        bottom - 10 * (lines.size() - i),
        (alpha << 24) | GOLD
      );
    }
  }

  private static Component hint(String what, Component... keys) {
    return Component.translatable(
      "hud.fallencrowns.mount." + what,
      (Object[]) keys
    );
  }

  private static void bar(
    GuiGraphics graphics,
    String name,
    int x,
    int y,
    float full
  ) {
    int filled = Math.round(BAR * Mth.clamp(full, 0, 1));
    graphics.blitSprite(sprite("mount_bar"), x - 1, y - 1, BAR + 2, 6);
    graphics.blitSprite(sprite(name), BAR, 4, 0, 0, x, y, filled, 4);
  }

  private static ResourceLocation sprite(String name) {
    return FallenCrowns.id("hud/" + name);
  }

  private MountHud() {}
}
