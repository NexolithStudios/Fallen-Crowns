package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.Keys;
import com.nexolith.fallencrowns.net.PowerPayload;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Pick a crown power or an art, then click one of the four slots. */
public class PowerScreen extends Screen {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/screen/powers.png"
  );
  private static final int WIDTH = 316;
  private static final int HEIGHT = 166;

  // The middle of every socket, in the order of the realms.
  private static final int[][] RING = {
    { 78, 31 },
    { 114, 46 },
    { 130, 83 },
    { 114, 119 },
    { 78, 135 },
    { 41, 119 },
    { 26, 83 },
    { 41, 46 },
  };
  private static final int[][] ARTS = {
    { 175, 41 },
    { 207, 41 },
    { 175, 79 },
    { 207, 79 },
    { 175, 117 },
    { 207, 117 },
  };
  private static final int[] SLOT_Y = { 37, 67, 97, 127 };
  private static final int SLOT_X = 257;
  private static final int CENTER_X = 78;
  private static final int CENTER_Y = 83;
  private static final int TOOLTIP_WIDTH = 170;

  @Nullable
  private Power picked;

  private int left;
  private int top;

  public PowerScreen() {
    super(Component.translatable("gui.fallencrowns.powers"));
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT) / 2;
  }

  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    renderTransparentBackground(graphics);
    graphics.blit(BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    graphics.drawCenteredString(font, title, width / 2, top - 12, 0xFFD76A);

    Powers.Data powers = Powers.of(minecraft.player);
    for (Power power : Power.values()) {
      int[] place = place(power);
      if (powers.has(power)) icon(graphics, power, place[0], place[1]);
      else {
        graphics.drawCenteredString(
          font,
          "?",
          left + place[0],
          top + place[1] - 4,
          0x5A5470
        );
      }
    }
    if (picked != null) icon(graphics, picked, CENTER_X, CENTER_Y);
    for (int slot = 0; slot < Powers.SLOTS; slot++) {
      Power power = powers.slot(slot);
      if (power != null) icon(graphics, power, SLOT_X, SLOT_Y[slot]);
      graphics.drawCenteredString(
        font,
        Keys.POWERS.get(slot).getTranslatedKeyMessage(),
        left + SLOT_X + 30,
        top + SLOT_Y[slot] - 4,
        0xFFE9B0
      );
    }
    tooltip(graphics, mouseX, mouseY);
  }

  /** The middle of its socket. */
  private static int[] place(Power power) {
    return power.isArt() ? ARTS[power.path().ordinal()] : RING[power.ordinal()];
  }

  private void icon(GuiGraphics graphics, Power power, int x, int y) {
    graphics.blitSprite(
      FallenCrowns.id("power/" + power.id),
      left + x - 12,
      top + y - 12,
      24,
      24
    );
  }

  private void tooltip(GuiGraphics graphics, int mouseX, int mouseY) {
    Power power = powerAt(mouseX, mouseY);
    if (power == null) {
      int slot = slotAt(mouseX, mouseY);
      if (slot >= 0) power = Powers.of(minecraft.player).slot(slot);
    }
    if (power == null) return;
    List<Component> lines = new ArrayList<>();
    lines.add(
      Component.translatable("power.fallencrowns." + power.id).withColor(
        power.color()
      )
    );
    lines.add(
      Component.translatable(
        "power.fallencrowns." + power.id + ".desc"
      ).withStyle(ChatFormatting.GRAY)
    );
    if (!Powers.of(minecraft.player).has(power)) {
      lines.add(lockedText(power).withStyle(ChatFormatting.RED));
    }
    graphics.renderTooltip(
      font,
      lines
        .stream()
        .flatMap(line -> font.split(line, TOOLTIP_WIDTH).stream())
        .toList(),
      mouseX,
      mouseY
    );
  }

  private static MutableComponent lockedText(Power power) {
    return power.isArt()
      ? Component.translatable(
          "gui.fallencrowns.powers.locked.art",
          power.path().title()
        )
      : Component.translatable(
          "gui.fallencrowns.powers.locked",
          Component.translatable("item.fallencrowns." + power.realm().crown)
        );
  }

  @Nullable
  private Power powerAt(double mouseX, double mouseY) {
    for (Power power : Power.values()) {
      int[] place = place(power);
      if (isAt(mouseX, mouseY, place[0], place[1], 14)) return power;
    }
    return null;
  }

  private int slotAt(double mouseX, double mouseY) {
    for (int slot = 0; slot < Powers.SLOTS; slot++) {
      if (isAt(mouseX, mouseY, SLOT_X, SLOT_Y[slot], 14)) return slot;
    }
    return -1;
  }

  private boolean isAt(double mouseX, double mouseY, int x, int y, int size) {
    return (
      Math.abs(mouseX - left - x) <= size && Math.abs(mouseY - top - y) <= size
    );
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    Power power = powerAt(mouseX, mouseY);
    if (power != null) {
      if (!Powers.of(minecraft.player).has(power)) return true;
      picked = picked == power ? null : power;
      click();
      return true;
    }
    int slot = slotAt(mouseX, mouseY);
    if (slot < 0) return super.mouseClicked(mouseX, mouseY, button);

    // With nothing picked, a click empties the slot.
    PacketDistributor.sendToServer(
      new PowerPayload(slot, picked == null ? Powers.EMPTY : picked.ordinal())
    );
    picked = null;
    click();
    return true;
  }

  private void click() {
    minecraft
      .getSoundManager()
      .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
