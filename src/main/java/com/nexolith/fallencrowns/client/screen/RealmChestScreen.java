package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.menu.RealmChestMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class RealmChestScreen extends AbstractContainerScreen<RealmChestMenu> {

  private final ResourceLocation background;

  public RealmChestScreen(
    RealmChestMenu menu,
    Inventory inventory,
    Component title
  ) {
    super(menu, inventory, title);
    background = FallenCrowns.id(
      "textures/gui/container/realm_chest_" + menu.realm.id + ".png"
    );
    imageHeight = 168;
  }

  @Override
  protected void renderBg(
    GuiGraphics graphics,
    float partialTick,
    int mouseX,
    int mouseY
  ) {
    graphics.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
  }

  // Minecraft's dark labels can't be read on these dark backgrounds.
  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.drawString(font, title, 10, titleLabelY, 0xFFE9B0);
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    renderTooltip(graphics, mouseX, mouseY);
  }
}
