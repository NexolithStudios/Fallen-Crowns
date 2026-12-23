package com.nexolith.fallencrowns.client.screen;

import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.entity.AltarBlockEntity;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.menu.AltarMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class AltarScreen extends AbstractContainerScreen<AltarMenu> {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/container/awakening_altar.png"
  );
  private static final ResourceLocation CIRCLE = FallenCrowns.id(
    "container/awakening_altar/circle"
  );

  public AltarScreen(AltarMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
  }

  @Override
  protected void renderBg(
    GuiGraphics graphics,
    float partialTick,
    int mouseX,
    int mouseY
  ) {
    graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    if (menu.progress() == 0) return;
    graphics.pose().pushPose();
    graphics.pose().translate(leftPos + 56, topPos + 43, 0);
    graphics
      .pose()
      .mulPose(Axis.ZP.rotationDegrees((menu.progress() + partialTick) * 9));
    graphics.blitSprite(CIRCLE, -32, -32, 64, 64);
    graphics.pose().popPose();
  }

  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    // The slots start so high up that the title only fits above them.
    graphics.drawCenteredString(font, title, imageWidth / 2, -12, 0xFFD76A);
    graphics.drawWordWrap(font, hint(), 108, 19, 58, 0xCFC6E8);
  }

  private Component hint() {
    ItemStack weapon = menu.weapon();
    Realm realm = AltarBlockEntity.realmOf(weapon);
    if (realm == null) return Component.translatable("gui.fallencrowns.altar");
    if (WeaponItem.isAwakened(weapon)) {
      return Component.translatable("tooltip.fallencrowns.awakened");
    }
    return Component.translatable(
      "gui.fallencrowns.altar.ore",
      AltarBlockEntity.ORE_PER_SLOT,
      Component.translatable("item.fallencrowns.raw_" + realm.metal)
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
    renderTooltip(graphics, mouseX, mouseY);
  }
}
