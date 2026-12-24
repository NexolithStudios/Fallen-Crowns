package com.nexolith.fallencrowns.client.screen.journal;

import com.nexolith.fallencrowns.net.TrackPayload;
import com.nexolith.fallencrowns.story.Tales;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Two pages of the journal. */
abstract class JournalTab {

  static final int INK = 0x4A3418;
  static final int FADED = 0x8A7048;
  static final int GOLD = 0x9A6410;
  static final int GREEN = 0x2F7A33;
  static final int RED = 0xA03A2A;

  protected final Minecraft minecraft = Minecraft.getInstance();
  protected final Font font = minecraft.font;
  protected int left; // of the words on the left page
  protected int right;
  protected int top;
  protected int bottom;

  void init(JournalScreen screen, int bookX, int bookY) {
    left = bookX + JournalScreen.LEFT_PAGE;
    right = bookX + JournalScreen.RIGHT_PAGE;
    top = bookY + JournalScreen.PAGE_TOP;
    bottom = bookY + JournalScreen.PAGE_BOTTOM;
  }

  abstract void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  );

  abstract boolean click(double mouseX, double mouseY);

  void scroll(double mouseX, double mouseY, double amount) {}

  void tick() {}

  protected LocalPlayer player() {
    return minecraft.player;
  }

  protected void header(GuiGraphics graphics, String name) {
    center(graphics, text("journal." + name), left, top, INK);
    int middle = left + JournalScreen.PAGE_WIDTH / 2;
    graphics.fill(middle - 40, top + 11, middle + 40, top + 12, 0x60906A30);
    graphics.fill(middle - 1, top + 10, middle + 2, top + 13, 0xFFB08030);
  }

  protected static Component text(String key, Object... more) {
    return Component.translatable("gui.fallencrowns." + key, more);
  }

  protected void center(
    GuiGraphics graphics,
    Component text,
    int page,
    int y,
    int color
  ) {
    int x = page + (JournalScreen.PAGE_WIDTH - font.width(text)) / 2;
    graphics.drawString(font, text, x, y, color, false);
  }

  /** As much of it as fits. */
  protected void draw(
    GuiGraphics graphics,
    Component text,
    int x,
    int y,
    int width,
    int color
  ) {
    graphics.drawString(
      font,
      Language.getInstance().getVisualOrder(font.ellipsize(text, width)),
      x,
      y,
      color,
      false
    );
  }

  protected void highlight(GuiGraphics graphics, int page, int y, int height) {
    graphics.fill(
      page - 2,
      y,
      page + JournalScreen.PAGE_WIDTH + 2,
      y + height,
      0x30A07020
    );
  }

  protected static boolean isOver(
    double mouseX,
    double mouseY,
    int x,
    int y,
    int width,
    int height
  ) {
    return (
      mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height
    );
  }

  // ---- the arrow on the screen ----

  /** One line at the end of the right page that follows a tale, or doesn't. */
  protected void drawFollow(
    GuiGraphics graphics,
    ResourceLocation tale,
    int mouseX,
    int mouseY
  ) {
    boolean followed = isFollowed(tale);
    Component line = text(followed ? "journal.followed" : "journal.follow");
    boolean over = isOverFollow(mouseX, mouseY);
    center(
      graphics,
      over ? line.copy().withStyle(ChatFormatting.UNDERLINE) : line,
      right,
      bottom - 9,
      followed ? GREEN : over ? GOLD : FADED
    );
  }

  private static boolean isFollowed(ResourceLocation tale) {
    return Tales.of(Minecraft.getInstance().player)
      .tracked()
      .equals(Optional.of(tale));
  }

  protected boolean isOverFollow(double mouseX, double mouseY) {
    return isOver(
      mouseX,
      mouseY,
      right,
      bottom - 11,
      JournalScreen.PAGE_WIDTH,
      13
    );
  }

  protected static void follow(ResourceLocation tale) {
    PacketDistributor.sendToServer(
      new TrackPayload(isFollowed(tale) ? Optional.empty() : Optional.of(tale))
    );
    JournalScreen.rustle();
  }
}
