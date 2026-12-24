package com.nexolith.fallencrowns.client.screen.journal;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.QuestLog;
import com.nexolith.fallencrowns.quest.Quest;
import com.nexolith.fallencrowns.story.Tale;
import com.nexolith.fallencrowns.story.Tales;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Side quests, everyday quests, and everything that is done. */
class QuestTab extends JournalTab {

  private static final int ROW = 13;
  private static final int LIST_TOP = 18;
  private static final int ICON = 10;
  private static final int WORDS_TOP = 28;
  private static final int REWARDS = 34; // from the end of the page

  /** Either a side quest or an everyday one, or the name of a section. */
  private record Row(Component text, ResourceLocation tale, Quest quest) {}

  private final LongText words = new LongText();
  private Row chosen;
  private int scroll;

  private List<Row> rows() {
    List<Row> rows = new ArrayList<>();
    addTales(rows, Tales.of(player()).active().keySet());
    for (Quest quest : QuestLog.all()) {
      rows.add(new Row(quest.title(), null, quest));
    }
    if (!rows.isEmpty()) {
      rows.addFirst(new Row(text("journal.quests.open"), null, null));
    }
    List<Row> done = new ArrayList<>();
    addTales(done, Tales.of(player()).done());
    if (!done.isEmpty()) {
      rows.add(new Row(text("journal.quests.done"), null, null));
      rows.addAll(done);
    }
    return rows;
  }

  private void addTales(List<Row> rows, Collection<ResourceLocation> tales) {
    tales
      .stream()
      .filter(id -> {
        Tale tale = Tales.all(player().level()).get(id);
        return tale != null && !tale.isStory();
      })
      .sorted()
      .forEach(id -> rows.add(new Row(Tale.title(id), id, null)));
  }

  private static boolean isSection(Row row) {
    return row.tale == null && row.quest == null;
  }

  private Row chosen(List<Row> rows) {
    if (chosen != null && rows.contains(chosen)) return chosen;
    return rows
      .stream()
      .filter(row -> !isSection(row))
      .findFirst()
      .orElse(null);
  }

  private int visible() {
    return (bottom - top - LIST_TOP) / ROW;
  }

  @Override
  void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    header(graphics, "quests");
    List<Row> rows = rows();
    if (rows.isEmpty()) {
      graphics.drawWordWrap(
        font,
        text("quests.none"),
        left,
        top + LIST_TOP + 4,
        JournalScreen.PAGE_WIDTH,
        FADED
      );
      return;
    }
    scroll = Mth.clamp(scroll, 0, Math.max(0, rows.size() - visible()));
    Row open = chosen(rows);
    for (int i = 0; i < Math.min(visible(), rows.size()); i++) {
      drawRow(graphics, rows.get(i + scroll), open, top + LIST_TOP + i * ROW);
    }
    if (open == null) return;
    if (open.quest != null) drawQuest(graphics, open.quest, mouseX, mouseY);
    else drawTale(graphics, open.tale, mouseX, mouseY);
  }

  private void drawRow(GuiGraphics graphics, Row row, Row open, int y) {
    if (isSection(row)) {
      graphics.drawString(font, row.text, left, y + 2, FADED, false);
      return;
    }
    if (row.equals(open)) highlight(graphics, left, y - 2, ROW - 1);
    boolean ready =
      row.quest != null
        ? QuestLog.isReady(row.quest)
        : Tales.of(player()).done().contains(row.tale);
    if (ready) {
      graphics.blitSprite(FallenCrowns.id("journal/check"), left + 1, y, 8, 8);
    } else {
      graphics.fill(left + 4, y + 3, left + 6, y + 5, 0xFF000000 | FADED);
    }
    draw(
      graphics,
      row.text,
      left + ICON + 2,
      y,
      JournalScreen.PAGE_WIDTH - ICON - 2,
      ready && row.quest == null ? FADED : INK
    );
  }

  private void drawTale(
    GuiGraphics graphics,
    ResourceLocation id,
    int mouseX,
    int mouseY
  ) {
    Tale tale = Tales.all(player().level()).get(id);
    if (tale == null) return;
    boolean active = Tales.of(player()).active().containsKey(id);
    drawTitle(graphics, Tale.title(id), tale.giver());
    StoryTab.write(this, words.clear(), id);
    int end = bottom - (active ? 14 : 0);
    if (active && !tale.rewards().isEmpty()) end -= REWARDS - 12;
    words.draw(
      graphics,
      right,
      top + WORDS_TOP,
      JournalScreen.PAGE_WIDTH,
      end - top - WORDS_TOP
    );
    if (!active) return;
    drawRewards(graphics, tale.rewards(), bottom - REWARDS, mouseX, mouseY);
    drawFollow(graphics, id, mouseX, mouseY);
  }

  private void drawTitle(GuiGraphics graphics, Component title, String giver) {
    center(graphics, title, right, top, INK);
    center(
      graphics,
      text(
        "journal.from",
        Component.translatable("entity.fallencrowns.npc_" + giver)
      ),
      right,
      top + 11,
      FADED
    );
  }

  private void drawQuest(
    GuiGraphics graphics,
    Quest quest,
    int mouseX,
    int mouseY
  ) {
    drawTitle(graphics, quest.title(), quest.kind().giver);
    int count = QuestLog.count(quest);
    words.clear();
    if (QuestLog.isReady(quest)) {
      words.add(
        text(
          "quests.ready",
          Component.translatable(
            "entity.fallencrowns.npc_" + quest.kind().giver
          )
        ),
        GREEN,
        9
      );
    } else {
      words.add(Component.literal(count + " / " + quest.kind().goal), RED, 9);
    }
    words.add(quest.description(), INK, 0);
    words.draw(
      graphics,
      right,
      top + WORDS_TOP,
      JournalScreen.PAGE_WIDTH,
      bottom - REWARDS - top - WORDS_TOP
    );
    drawRewards(graphics, quest.rewards(), bottom - 18, mouseX, mouseY);
  }

  private void drawRewards(
    GuiGraphics graphics,
    List<ItemStack> rewards,
    int y,
    int mouseX,
    int mouseY
  ) {
    int x = right + (JournalScreen.PAGE_WIDTH - rewards.size() * 20 + 4) / 2;
    ItemStack hovered = ItemStack.EMPTY;
    for (ItemStack reward : rewards) {
      graphics.renderItem(reward, x, y);
      graphics.renderItemDecorations(font, reward, x, y);
      if (isOver(mouseX, mouseY, x, y, 16, 16)) hovered = reward;
      x += 20;
    }
    if (!hovered.isEmpty()) {
      graphics.renderTooltip(font, hovered, mouseX, mouseY);
    }
  }

  @Override
  boolean click(double mouseX, double mouseY) {
    List<Row> rows = rows();
    Row open = chosen(rows);
    if (
      open != null &&
      open.tale != null &&
      isOverFollow(mouseX, mouseY) &&
      Tales.of(player()).active().containsKey(open.tale)
    ) {
      follow(open.tale);
      return true;
    }
    int row = scroll + (int) Math.floor((mouseY - top - LIST_TOP + 2) / ROW);
    if (
      !isOver(mouseX, mouseY, left, top, JournalScreen.PAGE_WIDTH, 200) ||
      row < scroll ||
      row >= rows.size() ||
      isSection(rows.get(row))
    ) return false;
    chosen = rows.get(row);
    words.toTop();
    JournalScreen.rustle();
    return true;
  }

  @Override
  void scroll(double mouseX, double mouseY, double amount) {
    if (mouseX >= right) words.scroll(amount);
    else scroll -= (int) Math.signum(amount);
  }
}
