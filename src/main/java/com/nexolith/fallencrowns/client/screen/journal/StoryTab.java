package com.nexolith.fallencrowns.client.screen.journal;

import com.nexolith.fallencrowns.client.screen.StorybookScreen;
import com.nexolith.fallencrowns.story.Goal;
import com.nexolith.fallencrowns.story.Journal;
import com.nexolith.fallencrowns.story.Step;
import com.nexolith.fallencrowns.story.Tale;
import com.nexolith.fallencrowns.story.Tales;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The chapters on the left, what happened in one of them on the right. */
class StoryTab extends JournalTab {

  private static final int ROW = 13;
  private static final int LIST_TOP = 18;
  private static final int NUMBER = 15;
  private static final int PICTURE = 58;
  private static final int WORDS_TOP = PICTURE + 18;

  private final LongText words = new LongText();
  private ResourceLocation chosen;

  private static Registry<Tale> tales(JournalTab tab) {
    return Tales.all(tab.player().level());
  }

  private List<ResourceLocation> chapters() {
    return tales(this)
      .entrySet()
      .stream()
      .filter(entry -> entry.getValue().isStory())
      .sorted(Comparator.comparing(entry -> entry.getValue().chapter()))
      .map(entry -> entry.getKey().location())
      .toList();
  }

  private boolean isKnown(ResourceLocation tale) {
    Journal journal = Tales.of(player());
    return journal.active().containsKey(tale) || journal.done().contains(tale);
  }

  /** The last chapter that has begun, unless something else was clicked. */
  private ResourceLocation chosen() {
    if (chosen != null && isKnown(chosen)) return chosen;
    return chapters()
      .stream()
      .filter(this::isKnown)
      .reduce((first, second) -> second)
      .orElse(null);
  }

  @Override
  void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    header(graphics, "story");
    ResourceLocation open = chosen();
    int y = top + LIST_TOP;
    for (ResourceLocation tale : chapters()) {
      if (tale.equals(open)) highlight(graphics, left, y - 2, ROW - 1);
      drawRow(graphics, tale, y);
      y += ROW;
    }
    if (open != null) drawChapter(graphics, open, mouseX, mouseY);
  }

  private void drawRow(GuiGraphics graphics, ResourceLocation tale, int y) {
    String number = roman(tales(this).get(tale).chapter());
    boolean known = isKnown(tale);
    boolean active = Tales.of(player()).active().containsKey(tale);
    int color = active ? GOLD : known ? INK : 0xC4AE82;
    graphics.drawString(
      font,
      number,
      left + NUMBER - 5 - font.width(number),
      y,
      color,
      false
    );
    draw(
      graphics,
      known ? Tale.title(tale) : text("journal.unknown"),
      left + NUMBER,
      y,
      JournalScreen.PAGE_WIDTH - NUMBER + 5,
      color
    );
  }

  static String roman(int number) {
    int[] values = { 10, 9, 5, 4, 1 };
    String[] letters = { "X", "IX", "V", "IV", "I" };
    StringBuilder roman = new StringBuilder();
    for (int i = 0; i < values.length; i++) {
      while (number >= values[i]) {
        roman.append(letters[i]);
        number -= values[i];
      }
    }
    return roman.toString();
  }

  private void drawChapter(
    GuiGraphics graphics,
    ResourceLocation tale,
    int mouseX,
    int mouseY
  ) {
    ResourceLocation picture = tale.withPath(
      path -> "textures/gui/journal/" + path + ".png"
    );
    graphics.blit(
      picture,
      right,
      top - 2,
      0,
      0,
      JournalScreen.PAGE_WIDTH,
      PICTURE,
      JournalScreen.PAGE_WIDTH,
      PICTURE
    );
    center(graphics, Tale.title(tale), right, top + PICTURE + 3, INK);
    write(this, words.clear(), tale);
    words.draw(
      graphics,
      right,
      top + WORDS_TOP,
      JournalScreen.PAGE_WIDTH,
      bottom - 14 - top - WORDS_TOP
    );
    if (Tales.of(player()).active().containsKey(tale)) {
      drawFollow(graphics, tale, mouseX, mouseY);
    } else if (book(tale).isPresent()) {
      center(
        graphics,
        text("journal.again"),
        right,
        bottom - 9,
        isOverFollow(mouseX, mouseY) ? GOLD : FADED
      );
    }
  }

  /** What to do now, and then everything that happened so far. */
  static void write(JournalTab tab, LongText words, ResourceLocation id) {
    Journal journal = Tales.of(tab.player());
    Tale tale = tales(tab).get(id);
    if (tale == null) return;
    Journal.Progress progress = journal.active().get(id);
    int done = progress == null ? tale.steps().size() : progress.step();
    Step step = Tales.step(tab.player(), id);
    if (progress != null && step != null) {
      words.add(goal(tab, id, done, step, progress.count()), RED, 9);
    }
    for (int i = 0; i < done; i++) words.add(Tale.log(id, i), INK, 0);
  }

  private static Component goal(
    JournalTab tab,
    ResourceLocation id,
    int number,
    Step step,
    int count
  ) {
    if (step.goal() == Goal.BRING) {
      count = tab.player().getInventory().countItem(Tales.item(step));
    }
    Component goal = Tale.goal(id, number);
    return step.count() == 1
      ? goal
      : text(
          "journal.count",
          goal,
          Math.min(count, step.count()),
          step.count()
        );
  }

  /** The pictures of this chapter, to see them once more. */
  private Optional<String> book(ResourceLocation id) {
    Tale tale = tales(this).get(id);
    return tale.closing().or(tale::opening);
  }

  @Override
  boolean click(double mouseX, double mouseY) {
    ResourceLocation open = chosen();
    if (open != null && isOverFollow(mouseX, mouseY)) {
      if (Tales.of(player()).active().containsKey(open)) follow(open);
      else book(open).ifPresent(book ->
        minecraft.setScreen(new StorybookScreen(book))
      );
      return true;
    }
    List<ResourceLocation> chapters = chapters();
    int row = (int) Math.floor((mouseY - top - LIST_TOP + 2) / ROW);
    if (
      !isOver(mouseX, mouseY, left, top, JournalScreen.PAGE_WIDTH, 200) ||
      row < 0 ||
      row >= chapters.size() ||
      !isKnown(chapters.get(row))
    ) return false;
    chosen = chapters.get(row);
    words.toTop();
    JournalScreen.rustle();
    return true;
  }

  @Override
  void scroll(double mouseX, double mouseY, double amount) {
    words.scroll(amount);
  }
}
