package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.block.entity.StationBlockEntity.Station;
import com.nexolith.fallencrowns.menu.StationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The forge and the campfire. */
public class StationScreen extends AbstractContainerScreen<StationMenu> {

  private final boolean forge;
  private final ResourceLocation background;
  private final ResourceLocation progress;
  private final ResourceLocation lit;
  private RecipePanel recipes;

  public StationScreen(StationMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    String id = menu.station().id;
    forge = menu.station() == Station.FORGE;
    background = FallenCrowns.id("textures/gui/container/" + id + ".png");
    progress = FallenCrowns.id("container/" + id + "/progress");
    lit = FallenCrowns.id("container/" + id + "/lit");
  }

  @Override
  protected void init() {
    super.init();
    leftPos = Math.max(leftPos, RecipePanel.WIDTH + 4);
    recipes = new RecipePanel(
      menu,
      leftPos - RecipePanel.WIDTH - 2,
      topPos,
      imageHeight
    );
  }

  @Override
  protected void containerTick() {
    recipes.tick();
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    return (
      recipes.click(mouseX, mouseY) ||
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
    return (
      recipes.scroll(mouseX, mouseY, scrollY) ||
      super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    );
  }

  // Otherwise clicking the list would throw away the item you are holding.
  @Override
  protected boolean hasClickedOutside(
    double mouseX,
    double mouseY,
    int guiLeft,
    int guiTop,
    int button
  ) {
    return (
      !recipes.contains(mouseX, mouseY) &&
      super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button)
    );
  }

  @Override
  protected void renderBg(
    GuiGraphics graphics,
    float partialTick,
    int mouseX,
    int mouseY
  ) {
    graphics.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    int arrow = Mth.ceil(menu.progress() * (forge ? 30 : 26));
    if (arrow > 0) {
      graphics.blitSprite(
        progress,
        forge ? 30 : 26,
        17,
        0,
        0,
        leftPos + (forge ? 80 : 68),
        topPos + (forge ? 37 : 23),
        arrow,
        17
      );
    }
    // The flame burns down from the top.
    int flame = Mth.ceil(menu.burning() * 14);
    if (flame > 0) {
      graphics.blitSprite(
        lit,
        14,
        14,
        0,
        14 - flame,
        leftPos + (forge ? 54 : 76),
        topPos + (forge ? 59 : 57) + 14 - flame,
        14,
        flame
      );
    }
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
    recipes.render(graphics, mouseX, mouseY);
    renderTooltip(graphics, mouseX, mouseY);
  }
}
