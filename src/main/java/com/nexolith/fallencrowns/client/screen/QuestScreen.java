package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.quest.Quest;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** An open book: your quests on the left, the one you clicked on the right. */
public class QuestScreen extends Screen {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/screen/quest_log.png"
  );
  private static final int WIDTH = 256;
  private static final int HEIGHT = 180;
  private static final int LEFT_PAGE = 20;
  private static final int RIGHT_PAGE = 136;
  private static final int PAGE_WIDTH = 100;
  private static final int LIST_TOP = 44;
  private static final int ROW = 19;
  private static final int INK = 0x4A3418;
  private static final int FADED_INK = 0x8A7048;
  private static final int GREEN_INK = 0x2F7A33;

  private static List<Integer> quests = List.of();
  private static List<Integer> progress = List.of();

  private int selected;
  private int left;
  private int top;

  public QuestScreen() {
    super(Component.translatable("gui.fallencrowns.quests"));
  }

  public static void update(List<Integer> active, List<Integer> counts) {
    quests = active;
    progress = counts;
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
    graphics.blit(BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 256, 180);
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    int page = left + LEFT_PAGE;
    graphics.drawString(font, title, page + 4, top + 26, INK, false);
    if (quests.isEmpty()) {
      graphics.drawWordWrap(
        font,
        Component.translatable("gui.fallencrowns.quests.none"),
        page + 4,
        top + LIST_TOP,
        PAGE_WIDTH - 6,
        FADED_INK
      );
      return;
    }
    selected = Math.min(selected, quests.size() - 1);
    for (int i = 0; i < quests.size(); i++) drawRow(graphics, page, i);
    drawDetails(graphics, mouseX, mouseY);
  }

  private void drawRow(GuiGraphics graphics, int page, int i) {
    Quest quest = Quest.byIndex(quests.get(i));
    int y = top + LIST_TOP + i * ROW;
    if (i == selected) {
      graphics.fill(page, y - 2, page + PAGE_WIDTH, y + ROW - 3, 0x30A07020);
    }
    FormattedCharSequence name = Language.getInstance().getVisualOrder(
      font.ellipsize(quest.title(), PAGE_WIDTH - 6)
    );
    graphics.drawString(font, name, page + 4, y, INK, false);
    graphics.fill(page + 4, y + 11, page + PAGE_WIDTH - 4, y + 13, 0x40604020);
    int filled = Math.round((PAGE_WIDTH - 8) * done(quest, i));
    graphics.fill(page + 4, y + 11, page + 4 + filled, y + 13, 0xFFC08A28);
  }

  private float done(Quest quest, int i) {
    return Math.min(1, (float) count(quest, i) / quest.kind().goal);
  }

  private int count(Quest quest, int i) {
    return quest.isDelivery()
      ? Math.min(
          quest.kind().goal,
          minecraft.player.getInventory().countItem(quest.wanted())
        )
      : progress.get(i);
  }

  private void drawDetails(GuiGraphics graphics, int mouseX, int mouseY) {
    Quest quest = Quest.byIndex(quests.get(selected));
    int page = left + RIGHT_PAGE;
    int y = top + 26;
    for (FormattedCharSequence line : font.split(
      quest.title(),
      PAGE_WIDTH - 4
    )) {
      graphics.drawString(font, line, page + 4, y, INK, false);
      y += 10;
    }
    y += 4;
    for (FormattedCharSequence line : font.split(
      quest.description(),
      PAGE_WIDTH - 4
    )) {
      graphics.drawString(font, line, page + 4, y, FADED_INK, false);
      y += 10;
    }
    y += 4;
    int count = count(quest, selected);
    boolean ready = count >= quest.kind().goal;
    graphics.drawString(
      font,
      Component.literal(count + " / " + quest.kind().goal),
      page + 4,
      y,
      ready ? GREEN_INK : INK,
      false
    );
    if (ready) {
      graphics.drawWordWrap(
        font,
        Component.translatable(
          "gui.fallencrowns.quests.ready",
          Component.translatable(
            "entity.fallencrowns.npc_" + quest.kind().giver
          )
        ),
        page + 4,
        y + 11,
        PAGE_WIDTH - 4,
        GREEN_INK
      );
    }
    int x = page + 4;
    for (ItemStack reward : quest.rewards()) {
      graphics.renderItem(reward, x, top + 142);
      graphics.renderItemDecorations(font, reward, x, top + 142);
      if (
        mouseX >= x &&
        mouseX < x + 16 &&
        mouseY >= top + 142 &&
        mouseY < top + 158
      ) graphics.renderTooltip(font, reward, mouseX, mouseY);
      x += 20;
    }
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    int row = (int) Math.floor((mouseY - top - LIST_TOP + 2) / ROW);
    if (
      mouseX >= left + LEFT_PAGE &&
      mouseX < left + LEFT_PAGE + PAGE_WIDTH &&
      row >= 0 &&
      row < quests.size()
    ) {
      selected = row;
      return true;
    }
    return super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
