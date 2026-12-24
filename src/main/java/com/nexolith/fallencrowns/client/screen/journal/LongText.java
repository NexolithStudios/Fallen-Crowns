package com.nexolith.fallencrowns.client.screen.journal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Words that can be longer than the page. The mouse wheel moves them. */
final class LongText {

  private static final int LINE = 10;
  private static final int GAP = 4;

  private record Part(Component text, int color, int indent) {}

  private final Font font = Minecraft.getInstance().font;
  private final List<Part> parts = new ArrayList<>();
  private int offset;
  private int hidden; // how far it can be moved

  LongText clear() {
    parts.clear();
    return this;
  }

  void add(Component text, int color, int indent) {
    parts.add(new Part(text, color, indent));
  }

  void toTop() {
    offset = 0;
  }

  void scroll(double amount) {
    offset = Mth.clamp(offset - (int) Math.round(amount * LINE), 0, hidden);
  }

  void draw(GuiGraphics graphics, int x, int y, int width, int height) {
    graphics.enableScissor(x - 8, y, x + width + 2, y + height);
    int at = y - offset;
    for (Part part : parts) {
      if (part.indent > 0) {
        // A little diamond in front of what is still to do.
        for (int i = 0; i < 3; i++) {
          graphics.fill(
            x + i,
            at + 3 - i + 1,
            x + 5 - i,
            at + 4 + i + 1,
            0xFF000000 | part.color
          );
        }
      }
      for (FormattedCharSequence line : font.split(
        part.text,
        width - part.indent
      )) {
        graphics.drawString(font, line, x + part.indent, at, part.color, false);
        at += LINE;
      }
      at += GAP;
    }
    graphics.disableScissor();
    hidden = Math.max(0, at + offset - GAP - y - height);
    offset = Math.min(offset, hidden);
    if (hidden > 0) {
      int bar = Math.max(10, (height * height) / (height + hidden));
      int top = y + ((height - bar) * offset) / hidden;
      graphics.fill(x + width + 3, y, x + width + 4, y + height, 0x30604020);
      graphics.fill(x + width + 3, top, x + width + 4, top + bar, 0xC0906A30);
    }
  }
}
