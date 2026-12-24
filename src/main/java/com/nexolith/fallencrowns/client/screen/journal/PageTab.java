package com.nexolith.fallencrowns.client.screen.journal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.story.Tales;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Three lost pages from every realm. */
class PageTab extends JournalTab {

  private static final int ROW = 17;
  private static final int LIST_TOP = 20;
  private static final int SHEET = 13;

  private final LongText words = new LongText();
  private String chosen = "";

  private List<String> found() {
    return Tales.of(player()).pages();
  }

  /** The newest one, unless something else was clicked. */
  private String chosen() {
    if (found().contains(chosen)) return chosen;
    return found().isEmpty() ? "" : found().getLast();
  }

  private int sheetX(int page) {
    return left + JournalScreen.PAGE_WIDTH - (Tales.PAGES - page + 1) * 15;
  }

  @Override
  void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    header(graphics, "pages");
    String open = chosen();
    for (Realm realm : Realm.values()) {
      int y = top + LIST_TOP + realm.ordinal() * ROW;
      graphics.blitSprite(
        FallenCrowns.id("journal/" + realm.id),
        left,
        y,
        13,
        13
      );
      draw(
        graphics,
        Component.translatable("realm.fallencrowns." + realm.id),
        left + 17,
        y + 3,
        62,
        INK
      );
      for (int page = 1; page <= Tales.PAGES; page++) {
        String id = realm.id + "_" + page;
        if (id.equals(open)) {
          graphics.fill(
            sheetX(page) - 1,
            y - 1,
            sheetX(page) + SHEET + 1,
            y + SHEET + 1,
            0x60A07020
          );
        }
        // The lost ones are only a hint. Words switch this off again.
        RenderSystem.enableBlend();
        graphics.blitSprite(
          FallenCrowns.id(
            "journal/" + (found().contains(id) ? "page" : "page_lost")
          ),
          sheetX(page),
          y,
          SHEET,
          SHEET
        );
      }
    }
    if (open.isEmpty()) {
      graphics.drawWordWrap(
        font,
        text("journal.pages.none"),
        right,
        top + LIST_TOP + 4,
        JournalScreen.PAGE_WIDTH,
        FADED
      );
      return;
    }
    String key = "page.fallencrowns." + open;
    List<FormattedCharSequence> title = font.split(
      Component.translatable(key),
      JournalScreen.PAGE_WIDTH
    );
    for (int i = 0; i < title.size(); i++) {
      graphics.drawString(
        font,
        title.get(i),
        right + (JournalScreen.PAGE_WIDTH - font.width(title.get(i))) / 2,
        top + i * 10,
        GOLD,
        false
      );
    }
    int line = top + title.size() * 10 + 2;
    int middle = right + JournalScreen.PAGE_WIDTH / 2;
    graphics.fill(middle - 30, line, middle + 30, line + 1, 0x60906A30);
    words.clear().add(Component.translatable(key + ".text"), INK, 0);
    words.draw(
      graphics,
      right,
      line + 7,
      JournalScreen.PAGE_WIDTH,
      bottom - line - 7
    );
  }

  @Override
  boolean click(double mouseX, double mouseY) {
    for (Realm realm : Realm.values()) {
      int y = top + LIST_TOP + realm.ordinal() * ROW;
      for (int page = 1; page <= Tales.PAGES; page++) {
        String id = realm.id + "_" + page;
        if (
          isOver(mouseX, mouseY, sheetX(page), y, SHEET, SHEET) &&
          found().contains(id)
        ) {
          chosen = id;
          words.toTop();
          JournalScreen.rustle();
          return true;
        }
      }
    }
    return false;
  }

  @Override
  void scroll(double mouseX, double mouseY, double amount) {
    words.scroll(amount);
  }
}
