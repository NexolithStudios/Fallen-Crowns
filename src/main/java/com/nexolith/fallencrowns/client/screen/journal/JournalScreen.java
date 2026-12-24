package com.nexolith.fallencrowns.client.screen.journal;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

/** An open book with four bookmarks: story, quests, creatures, lost pages. */
public class JournalScreen extends Screen {

  private static final ResourceLocation BOOK = FallenCrowns.id(
    "textures/gui/screen/journal.png"
  );

  static final int WIDTH = 304;
  static final int HEIGHT = 200;

  /** Where the words are, inside the book. */
  static final int LEFT_PAGE = 18;
  static final int RIGHT_PAGE = 160;
  static final int PAGE_WIDTH = 126;
  static final int PAGE_TOP = 18;
  static final int PAGE_BOTTOM = 182;

  private static final int TAB = 24;
  private static final int TAB_STEP = 28;
  private static final int TAB_LEFT = 20;

  private enum Tab {
    STORY,
    QUESTS,
    CREATURES,
    PAGES;

    String id() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  /** Opens where you left it. */
  private static Tab open = Tab.STORY;

  private final Map<Tab, JournalTab> tabs = new EnumMap<>(Tab.class);
  private int left;
  private int top;

  public JournalScreen() {
    super(Component.translatable("gui.fallencrowns.journal"));
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT + TAB - 6) / 2;
    if (tabs.isEmpty()) {
      tabs.put(Tab.STORY, new StoryTab());
      tabs.put(Tab.QUESTS, new QuestTab());
      tabs.put(Tab.CREATURES, new CreatureTab());
      tabs.put(Tab.PAGES, new PageTab());
    }
    tabs.values().forEach(tab -> tab.init(this, left, top));
  }

  @Override
  public void tick() {
    tabs.get(open).tick();
  }

  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    renderTransparentBackground(graphics);
    for (Tab tab : Tab.values()) {
      if (tab != open) drawTab(graphics, tab);
    }
    graphics.blit(BOOK, left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
    drawTab(graphics, open);
  }

  private int tabX(Tab tab) {
    return left + TAB_LEFT + tab.ordinal() * TAB_STEP;
  }

  private void drawTab(GuiGraphics graphics, Tab tab) {
    boolean chosen = tab == open;
    int y = top - TAB + (chosen ? 6 : 9);
    graphics.blitSprite(
      FallenCrowns.id("journal/" + (chosen ? "tab_open" : "tab")),
      tabX(tab),
      y,
      TAB,
      TAB
    );
    graphics.blitSprite(
      FallenCrowns.id("journal/" + tab.id()),
      tabX(tab) + 4,
      y + 3,
      16,
      16
    );
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    tabs.get(open).render(graphics, mouseX, mouseY, partialTick);
    Tab hovered = tabAt(mouseX, mouseY);
    if (hovered != null) {
      graphics.renderTooltip(
        font,
        Component.translatable("gui.fallencrowns.journal." + hovered.id()),
        mouseX,
        mouseY
      );
    }
  }

  private Tab tabAt(double mouseX, double mouseY) {
    if (mouseY < top - TAB + 6 || mouseY >= top + 4) return null;
    for (Tab tab : Tab.values()) {
      if (mouseX >= tabX(tab) && mouseX < tabX(tab) + TAB) return tab;
    }
    return null;
  }

  private void turnTo(Tab tab) {
    if (tab == open) return;
    open = tab;
    rustle();
  }

  /** The sound of a page. */
  static void rustle() {
    Minecraft.getInstance()
      .getSoundManager()
      .play(SimpleSoundInstance.forUI(ModSounds.PAGE.get(), 1));
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    Tab tab = tabAt(mouseX, mouseY);
    if (tab != null) {
      turnTo(tab);
      return true;
    }
    return (
      tabs.get(open).click(mouseX, mouseY) ||
      super.mouseClicked(mouseX, mouseY, button)
    );
  }

  @Override
  public boolean mouseScrolled(
    double mouseX,
    double mouseY,
    double scrollX,
    double scrollY
  ) {
    tabs.get(open).scroll(mouseX, mouseY, scrollY);
    return true;
  }

  @Override
  public boolean keyPressed(int key, int scanCode, int modifiers) {
    int turn = key == GLFW.GLFW_KEY_TAB ? 1 : 0;
    if (turn != 0) {
      if (hasShiftDown()) turn = -1;
      Tab[] all = Tab.values();
      turnTo(all[Math.floorMod(open.ordinal() + turn, all.length)]);
      return true;
    }
    return super.keyPressed(key, scanCode, modifiers);
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
