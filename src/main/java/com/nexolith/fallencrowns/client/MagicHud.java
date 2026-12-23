package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.item.StaffItem;
import com.nexolith.fallencrowns.item.TomeItem;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Crown powers in the right corner, spells of the held item in the left one. */
public final class MagicHud {

  private static final int SLOT_WIDTH = 28;
  private static final int SLOT_HEIGHT = 32;

  public static void render(GuiGraphics graphics, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    LocalPlayer player = mc.player;
    if (player == null || mc.options.hideGui || player.isSpectator()) return;
    drawPowers(graphics, player);
    drawSpells(graphics, player, delta.getGameTimeDeltaPartialTick(false));
  }

  private static void drawPowers(GuiGraphics graphics, LocalPlayer player) {
    Powers.Data powers = Powers.of(player);
    if (!powers.hasAny()) return;
    int x = graphics.guiWidth() - 4 - Powers.SLOTS * (SLOT_WIDTH + 2);
    int y = graphics.guiHeight() - SLOT_HEIGHT - 4;
    for (int i = 0; i < Powers.SLOTS; i++) {
      Power power = powers.slot(i);
      drawSlot(
        graphics,
        x + i * (SLOT_WIDTH + 2),
        y,
        "power_slot",
        power == null ? null : FallenCrowns.id("power/" + power.id),
        power == null ? 0 : powers.cooldown(player, power),
        Keys.POWERS.get(i).getTranslatedKeyMessage()
      );
    }
  }

  private static void drawSpells(
    GuiGraphics graphics,
    LocalPlayer player,
    float partialTick
  ) {
    ItemStack stack = player.getMainHandItem();
    List<Spell> spells;
    int selected = -1;
    if (stack.getItem() instanceof TomeItem tome) {
      spells = Spell.pages(tome.realm);
      selected = TomeItem.page(stack);
    } else if (stack.getItem() instanceof StaffItem staff) {
      spells = List.of(Spell.bolt(staff.realm));
    } else return;

    float cooldown = player
      .getCooldowns()
      .getCooldownPercent(stack.getItem(), partialTick);
    for (int i = 0; i < spells.size(); i++) {
      drawSlot(
        graphics,
        4 + i * (SLOT_WIDTH + 2),
        graphics.guiHeight() - SLOT_HEIGHT - 4,
        i == selected ? "spell_slot_selected" : "spell_slot",
        FallenCrowns.id("spell/" + spells.get(i).id),
        cooldown,
        null
      );
    }
  }

  private static void drawSlot(
    GuiGraphics graphics,
    int x,
    int y,
    String slot,
    @Nullable ResourceLocation icon,
    float cooldown,
    @Nullable Component label
  ) {
    graphics.blitSprite(
      FallenCrowns.id("hud/" + slot),
      x,
      y,
      SLOT_WIDTH,
      SLOT_HEIGHT
    );
    if (icon == null) return;
    graphics.blitSprite(icon, x + 6, y + 10, 16, 16);
    if (cooldown > 0) {
      int step = Math.clamp((int) ((1 - cooldown) * 16), 0, 15);
      graphics.blitSprite(
        FallenCrowns.id("hud/cooldown_" + (step < 10 ? "0" : "") + step),
        x + 5,
        y + 9,
        18,
        18
      );
    }
    if (label != null) {
      graphics.drawCenteredString(
        Minecraft.getInstance().font,
        label,
        x + SLOT_WIDTH / 2,
        y - 7,
        0xFFE9B0
      );
    }
  }

  private MagicHud() {}
}
