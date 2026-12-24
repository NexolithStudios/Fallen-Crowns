package com.nexolith.fallencrowns.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * A story told in pictures. Every picture is a little theater: layers of paper
 * that move past each other. A click or Space turns the page, Escape ends it.
 */
public class StorybookScreen extends Screen {

  /** How many pictures a book has. */
  private static final Map<String, Integer> BOOKS = Map.of(
    "intro",
    8,
    "ending",
    8
  );

  private static final int LAYERS = 3;
  private static final int PICTURE_WIDTH = 480;
  private static final int PICTURE_HEIGHT = 270;
  private static final int FADE = 24;
  private static final int LINE = 12;
  private static final float LETTERS_PER_TICK = 1.1F;
  private static final int READING_TICKS = 70; // after the last letter

  private final String book;
  private final int pictures;
  private int picture = 1;
  private int age;

  public StorybookScreen(String book) {
    super(CommonComponents.EMPTY);
    this.book = book;
    pictures = BOOKS.getOrDefault(book, 0);
  }

  private Component words() {
    return Component.translatable(
      "storybook.fallencrowns." + book + "." + picture
    );
  }

  private int typing() {
    return Mth.ceil(words().getString().length() / LETTERS_PER_TICK);
  }

  private int length() {
    return FADE + typing() + READING_TICKS + FADE;
  }

  @Override
  public void tick() {
    if (picture > pictures) {
      onClose();
      return;
    }
    age++;
    if (age >= length()) turn();
  }

  private void turn() {
    age = 0;
    picture++;
    if (picture > pictures) return;
    minecraft
      .getSoundManager()
      .play(SimpleSoundInstance.forUI(ModSounds.PAGE.get(), 0.8F));
  }

  // The first click finishes the sentence, the second one turns the page.
  private void hurry() {
    int read = FADE + typing();
    if (age < read) age = read;
    else age = Math.max(age, length() - FADE);
  }

  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    graphics.fill(0, 0, width, height, 0xFF000000);
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    if (picture > pictures) return;
    float time = age + partialTick;
    float light = Mth.clamp(Math.min(time, length() - time) / FADE, 0, 1);
    drawPicture(graphics, time / length(), light);
    drawWords(graphics, time, light);
    Component hint = Component.translatable(
      "storybook.fallencrowns.hint",
      picture,
      pictures
    );
    graphics.drawString(
      font,
      hint,
      width - font.width(hint) - 6,
      height - 12,
      0x60FFFFFF
    );
  }

  /** The closer a layer is, the more it moves and grows. */
  private void drawPicture(GuiGraphics graphics, float time, float light) {
    RenderSystem.enableBlend();
    graphics.setColor(light, light, light, 1);
    float fit = Math.max(
      (float) width / PICTURE_WIDTH,
      (float) height / PICTURE_HEIGHT
    );
    int side = picture % 2 == 0 ? -1 : 1;
    for (int layer = 0; layer < LAYERS; layer++) {
      float scale = fit * (1.02F + layer * 0.02F + time * 0.02F * (layer + 1));
      float shift = side * (time - 0.5F) * 7 * (layer + 1) * fit;
      graphics.pose().pushPose();
      graphics.pose().translate(width / 2F + shift, height / 2F, 0);
      graphics.pose().scale(scale, scale, 1);
      graphics.blit(
        layer(layer),
        -PICTURE_WIDTH / 2,
        -PICTURE_HEIGHT / 2,
        0,
        0,
        PICTURE_WIDTH,
        PICTURE_HEIGHT,
        PICTURE_WIDTH,
        PICTURE_HEIGHT
      );
      graphics.pose().popPose();
    }
    graphics.setColor(1, 1, 1, 1);
  }

  private ResourceLocation layer(int layer) {
    return FallenCrowns.id(
      "textures/gui/storybook/" + book + "_" + picture + "_" + layer + ".png"
    );
  }

  private void drawWords(GuiGraphics graphics, float time, float light) {
    int letters = (int) ((time - FADE * 0.5F) * LETTERS_PER_TICK);
    List<FormattedCharSequence> lines = font.split(
      words(),
      Math.min(340, width - 40)
    );
    int top = height - 34 - lines.size() * LINE;
    graphics.fillGradient(0, top - 40, width, height, 0, 0xE0000000);
    int alpha = Math.max(8, Math.round(light * 255)) << 24;
    if (light < 0.05F) return;
    for (FormattedCharSequence line : lines) {
      if (letters <= 0) return;
      graphics.drawCenteredString(
        font,
        Typed.first(line, letters),
        width / 2,
        top,
        alpha | 0xF4EAD0
      );
      letters -= Typed.length(line);
      top += LINE;
    }
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    hurry();
    return true;
  }

  @Override
  public boolean keyPressed(int key, int scanCode, int modifiers) {
    if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
      hurry();
      return true;
    }
    return super.keyPressed(key, scanCode, modifiers);
  }
}
