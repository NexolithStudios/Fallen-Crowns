package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A button that looks like the rest of our screens. */
class RealmButton extends Button {

  private static final ResourceLocation NORMAL = FallenCrowns.id(
    "widget/button"
  );
  private static final ResourceLocation HOVERED = FallenCrowns.id(
    "widget/button_hovered"
  );

  RealmButton(
    int x,
    int y,
    int width,
    int height,
    Component text,
    Runnable action
  ) {
    super(x, y, width, height, text, button -> action.run(), DEFAULT_NARRATION);
  }

  @Override
  protected void renderWidget(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    boolean bright = active && isHoveredOrFocused();
    graphics.blitSprite(
      bright ? HOVERED : NORMAL,
      getX(),
      getY(),
      getWidth(),
      getHeight()
    );
    renderString(
      graphics,
      Minecraft.getInstance().font,
      !active ? 0x7A7392 : bright ? 0xFFFFFF : 0xFFE9B0
    );
  }
}
