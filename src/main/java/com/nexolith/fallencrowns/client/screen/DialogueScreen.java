package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.net.DialogueChoicePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import com.nexolith.fallencrowns.quest.Dialogue;
import com.nexolith.fallencrowns.quest.Quest;
import com.nexolith.fallencrowns.quest.Townsfolk;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

public class DialogueScreen extends Screen {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/screen/dialogue.png"
  );
  private static final int WIDTH = 256;
  private static final int HEIGHT = 72;
  private static final int BUTTON_WIDTH = 82;

  private final Townsfolk folk;
  private final Component words;
  private final int state;
  private int left;
  private int top;
  private int buttons;

  public DialogueScreen(Townsfolk folk, DialoguePayload payload) {
    super(folk.getDisplayName());
    this.folk = folk;
    state = payload.state();
    words = words(payload);
  }

  private static Component words(DialoguePayload payload) {
    String role = "dialogue.fallencrowns." + payload.role();
    Quest quest = Quest.byIndex(payload.quest());
    return switch (payload.state()) {
      case Dialogue.OFFER -> Component.translatable(
        role + ".offer",
        quest.description()
      );
      case Dialogue.WAITING -> Component.translatable(
        role + ".waiting",
        quest.title()
      );
      case Dialogue.READY -> Component.translatable(role + ".ready");
      case Dialogue.THANKS -> Component.translatable(role + ".thanks");
      default -> Component.translatable(role + ".hello");
    };
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = height - HEIGHT - 64;
    buttons = 0;
    if (state == Dialogue.OFFER) {
      button("gui.fallencrowns.accept", () -> choose(Dialogue.ACCEPT, true));
    } else if (state == Dialogue.READY) {
      button("gui.fallencrowns.hand_in", () -> choose(Dialogue.HAND_IN, false));
    }
    button("gui.fallencrowns.trade", () -> choose(Dialogue.TRADE, true));
    button("gui.fallencrowns.goodbye", this::onClose);
  }

  private void button(String text, Runnable action) {
    addRenderableWidget(
      Button.builder(Component.translatable(text), pressed -> action.run())
        .bounds(
          left + buttons * (BUTTON_WIDTH + 5),
          top + HEIGHT + 4,
          BUTTON_WIDTH,
          20
        )
        .build()
    );
    buttons++;
  }

  private void choose(int choice, boolean close) {
    PacketDistributor.sendToServer(
      new DialogueChoicePayload(folk.getId(), choice)
    );
    if (close) onClose();
  }

  @Override
  public void tick() {
    if (folk.isRemoved() || folk.distanceTo(minecraft.player) > 8) onClose();
  }

  // Keep the world visible, you are talking to somebody in it.
  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    graphics.blit(BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 256, 128);
    InventoryScreen.renderEntityInInventoryFollowsMouse(
      graphics,
      left + 12,
      top + 14,
      left + 54,
      top + 58,
      36,
      0.6F,
      left + 50,
      top + 36,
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
    graphics.drawString(font, title, left + 64, top + 13, 0xFFD76A);
    graphics.drawWordWrap(font, words, left + 64, top + 25, 180, 0xE8E4DA);
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
