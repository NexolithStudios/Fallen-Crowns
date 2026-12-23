package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.net.OpenHeroPayload;
import com.nexolith.fallencrowns.trinket.Trinket;
import com.nexolith.fallencrowns.trinket.Trinkets;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The way from the inventory to your trinkets, and gliding with a cloak. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class TrinketClient {

  private static final double GLIDE_FALL = -0.1;
  private static final double GLIDE_PUSH = 0.032;

  private static final WidgetSprites BUTTON = new WidgetSprites(
    FallenCrowns.id("hud/hero_button"),
    FallenCrowns.id("hud/hero_button_hovered")
  );

  private static ImageButton button;

  @SubscribeEvent
  static void onOpen(ScreenEvent.Init.Post event) {
    if (!(event.getScreen() instanceof InventoryScreen screen)) return;
    button = new ImageButton(0, 0, 20, 18, BUTTON, pressed ->
      PacketDistributor.sendToServer(new OpenHeroPayload())
    );
    button.setTooltip(
      Tooltip.create(Component.translatable("gui.fallencrowns.hero"))
    );
    move(screen);
    event.addListener(button);
  }

  // The recipe book pushes the inventory to the side.
  @SubscribeEvent
  static void onRender(ScreenEvent.Render.Pre event) {
    if (
      button != null && event.getScreen() instanceof InventoryScreen screen
    ) move(screen);
  }

  private static void move(InventoryScreen screen) {
    button.setPosition(screen.getGuiLeft() + 126, screen.height / 2 - 22);
  }

  // With the cloak of the storm, holding jump turns a fall into a glide.
  @SubscribeEvent
  static void onMove(MovementInputUpdateEvent event) {
    if (
      !(event.getEntity() instanceof LocalPlayer player) ||
      !event.getInput().jumping ||
      player.onGround() ||
      player.isInWater() ||
      player.isPassenger() ||
      player.getAbilities().flying ||
      player.isFallFlying() ||
      player.getDeltaMovement().y > GLIDE_FALL ||
      !Trinkets.wears(player, Trinket.STORM_CLOAK)
    ) return;
    Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
    Vec3 motion = player.getDeltaMovement();
    player.setDeltaMovement(
      motion.x + look.x * GLIDE_PUSH,
      GLIDE_FALL,
      motion.z + look.z * GLIDE_PUSH
    );
  }

  private TrinketClient() {}
}
