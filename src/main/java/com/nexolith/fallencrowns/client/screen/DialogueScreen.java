package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.net.DialogueChoicePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import com.nexolith.fallencrowns.net.DialoguePayload.Topic;
import com.nexolith.fallencrowns.quest.Townsfolk;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Somebody talks, letter by letter, and below are your answers. */
public class DialogueScreen extends Screen {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/screen/dialogue.png"
  );
  private static final int WIDTH = 300;
  private static final int HEIGHT = 86;
  private static final int TEXT_LEFT = 70;
  private static final int TEXT_WIDTH = 218;
  private static final int LINE = 10;
  private static final int BUTTON = 18;
  private static final int GAP = 2;
  private static final int ROWS = 4;
  private static final int LETTERS_PER_TICK = 2;

  private final Townsfolk folk;
  private List<DialoguePayload.Line> lines;
  private List<Topic> topics;
  private final List<TopicButton> buttons = new ArrayList<>();
  private int line;
  private int letters;
  private int left;
  private int top;

  public DialogueScreen(Townsfolk folk, DialoguePayload payload) {
    super(folk.getDisplayName());
    this.folk = folk;
    lines = payload.lines();
    topics = payload.topics();
  }

  /** The same person goes on. */
  public void update(DialoguePayload payload) {
    lines = payload.lines();
    topics = payload.topics();
    line = 0;
    letters = 0;
    rebuildWidgets();
  }

  public boolean isWith(Townsfolk other) {
    return folk == other;
  }

  private boolean isTyping() {
    return letters < text().getString().length();
  }

  private Component text() {
    return lines.get(line).text();
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = height - HEIGHT - ROWS * (BUTTON + GAP) - 8;
    buttons.clear();
    if (line < lines.size() - 1) {
      add(new Topic("", lines.get(line).answer(), Topic.PLAIN), this::next);
    } else {
      for (Topic topic : topics) add(topic, () -> choose(topic));
    }
    place();
    show();
  }

  private void add(Topic topic, Runnable action) {
    buttons.add(addRenderableWidget(new TopicButton(topic, action)));
  }

  // Few answers get a line each, many share it.
  private void place() {
    int columns = buttons.size() > ROWS ? 2 : 1;
    int wide = (WIDTH - (columns - 1) * GAP) / columns;
    for (int i = 0; i < buttons.size(); i++) {
      buttons.get(i).setWidth(wide);
      buttons.get(i).setX(left + (i % columns) * (wide + GAP));
      buttons.get(i).setY(top + HEIGHT + 3 + (i / columns) * (BUTTON + GAP));
    }
  }

  private void show() {
    buttons.forEach(button -> button.visible = !isTyping());
  }

  private void next() {
    line++;
    letters = 0;
    rebuildWidgets();
  }

  private void choose(Topic topic) {
    PacketDistributor.sendToServer(
      new DialogueChoicePayload(folk.getId(), topic.choice())
    );
  }

  @Override
  public void tick() {
    if (folk.isRemoved() || folk.distanceTo(minecraft.player) > 8) {
      onClose();
      return;
    }
    if (!isTyping()) return;
    letters += LETTERS_PER_TICK;
    show();
  }

  private boolean hurry() {
    if (!isTyping()) return false;
    letters = text().getString().length();
    show();
    return true;
  }

  // Keep the world visible, you are talking to somebody in it.
  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    graphics.blit(BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 512, 128);
    InventoryScreen.renderEntityInInventoryFollowsMouse(
      graphics,
      left + 12,
      top + 13,
      left + 60,
      top + 73,
      42,
      0.6F,
      left + 60,
      top + 42,
      folk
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
    graphics.drawString(font, title, left + TEXT_LEFT, top + 11, 0xFFD76A);
    int shown = letters;
    int y = top + 23;
    for (FormattedCharSequence row : font.split(text(), TEXT_WIDTH)) {
      if (shown <= 0) break;
      graphics.drawString(
        font,
        Typed.first(row, shown),
        left + TEXT_LEFT,
        y,
        0xE8E4DA
      );
      shown -= Typed.length(row) + 1;
      y += LINE;
    }
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    return hurry() || super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean keyPressed(int key, int scanCode, int modifiers) {
    if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
      if (!hurry() && getFocused() == null) buttons.getFirst().onPress();
      return true;
    }
    int number = key - GLFW.GLFW_KEY_1;
    if (number >= 0 && number < buttons.size() && !isTyping()) {
      buttons.get(number).onPress();
      return true;
    }
    return super.keyPressed(key, scanCode, modifiers);
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  /** An answer, with the same mark as above their head. */
  private static class TopicButton extends RealmButton {

    private final Topic topic;

    TopicButton(Topic topic, Runnable action) {
      super(0, 0, 100, BUTTON, topic.text(), action);
      this.topic = topic;
    }

    @Override
    protected void renderWidget(
      GuiGraphics graphics,
      int mouseX,
      int mouseY,
      float partialTick
    ) {
      super.renderWidget(graphics, mouseX, mouseY, partialTick);
      if (topic.icon().isEmpty()) return;
      graphics.blitSprite(
        FallenCrowns.id("mark/" + topic.icon()),
        getX() + 4,
        getY() + 3,
        12,
        12
      );
    }
  }
}
