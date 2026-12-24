package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Find;
import com.nexolith.fallencrowns.loot.Quality;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Matrix4f;

/** Shows how good a find is: in its tooltip, in its slot and on the ground. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class FindClient {

  private static final double BEAM_RANGE = 48;

  @SubscribeEvent
  static void onTooltip(ItemTooltipEvent event) {
    Find find = Find.of(event.getItemStack());
    if (find == null) return;
    List<Component> lines = event.getToolTip();
    int at = 1;
    lines.add(at++, find.quality().title());
    for (Bonus bonus : Bonus.values()) {
      Integer amount = find.bonuses().get(bonus);
      if (amount == null) continue;
      lines.add(at++, bonus.line(amount).withStyle(ChatFormatting.AQUA));
    }
    if (!Screen.hasShiftDown()) {
      lines.add(hint("more"));
      return;
    }
    Quality quality = find.quality();
    lines.add(hint("forge"));
    lines.add(hint("altar", quality.rerollPrice()));
    if (!quality.isBest()) {
      lines.add(
        hint(
          "upgrade",
          quality.upgradePrice(),
          Component.translatable("item.fallencrowns." + quality.upgradeItem())
        )
      );
    }
  }

  private static Component hint(String key, Object... args) {
    return Component.translatable(
      "tooltip.fallencrowns.find." + key,
      args
    ).withStyle(ChatFormatting.DARK_GRAY);
  }

  // A glow in the slot, behind the item.
  public static void registerDecorations(RegisterItemDecorationsEvent event) {
    ModItems.ITEMS.getEntries().forEach(item -> {
      if (Bonus.Kind.of(item.get()) != null) {
        event.register(item.get(), FindClient::drawSlot);
      }
    });
  }

  private static boolean drawSlot(
    GuiGraphics graphics,
    Font font,
    ItemStack stack,
    int x,
    int y
  ) {
    Find find = Find.of(stack);
    if (find == null) return false;
    int color = find.quality().color;
    graphics.fillGradient(
      x,
      y,
      x + 16,
      y + 16,
      0x18000000 | color,
      0x90000000 | color
    );
    return false;
  }

  // ---- on the ground ----

  @SubscribeEvent
  static void onRender(RenderLevelStageEvent event) {
    if (event.getStage() != Stage.AFTER_ENTITIES) return;
    Minecraft mc = Minecraft.getInstance();
    Vec3 camera = event.getCamera().getPosition();
    float partialTick = event
      .getPartialTick()
      .getGameTimeDeltaPartialTick(false);
    MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
    for (Entity entity : mc.level.entitiesForRendering()) {
      if (
        !(entity instanceof ItemEntity item) ||
        item.distanceToSqr(camera) > BEAM_RANGE * BEAM_RANGE
      ) continue;
      Find find = Find.of(item.getItem());
      if (find == null || find.quality() == Quality.UNCOMMON) continue;
      Vec3 at = item.getPosition(partialTick).subtract(camera);
      PoseStack pose = event.getPoseStack();
      pose.pushPose();
      pose.translate(at.x, at.y + 0.1, at.z);
      pose.mulPose(Axis.YP.rotationDegrees(180 - event.getCamera().getYRot()));
      float grown = Math.min(1, (item.tickCount + partialTick) / 12);
      drawBeam(pose.last().pose(), buffers, find.quality(), grown);
      pose.popPose();
    }
    buffers.endBatch(RenderType.lightning());
  }

  // It always turns to you, so two flat stripes are enough.
  private static void drawBeam(
    Matrix4f pose,
    MultiBufferSource buffers,
    Quality quality,
    float grown
  ) {
    VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
    float height = grown * (0.6F + quality.ordinal() * 0.7F);
    stripe(buffer, pose, 0.16F, height, 0x60000000 | quality.color);
    stripe(buffer, pose, 0.05F, height * 0.9F, 0xA0000000 | quality.color);
    stripe(buffer, pose, 0.02F, height * 0.8F, 0xC0FFFFFF);
  }

  private static void stripe(
    VertexConsumer buffer,
    Matrix4f pose,
    float width,
    float height,
    int color
  ) {
    int clear = color & 0xFFFFFF;
    buffer.addVertex(pose, -width, 0, 0).setColor(color);
    buffer.addVertex(pose, width, 0, 0).setColor(color);
    buffer.addVertex(pose, width * 0.4F, height, 0).setColor(clear);
    buffer.addVertex(pose, -width * 0.4F, height, 0).setColor(clear);
  }

  // You can hear the really good ones drop.
  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null || mc.isPaused()) return;
    for (Entity entity : mc.level.entitiesForRendering()) {
      if (!(entity instanceof ItemEntity item) || item.tickCount != 3) continue;
      Find find = Find.of(item.getItem());
      if (find == null || find.quality().ordinal() < Quality.EPIC.ordinal()) {
        continue;
      }
      float pitch = find.quality() == Quality.EPIC ? 1.2F : 0.8F;
      item.playSound(
        ModSounds.FIND.get(),
        1,
        pitch + Mth.randomBetween(item.getRandom(), 0, 0.1F)
      );
    }
  }

  private FindClient() {}
}
