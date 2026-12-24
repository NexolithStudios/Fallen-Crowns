package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.net.SipPayload;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.survival.Body;
import com.nexolith.fallencrowns.survival.Clothing;
import com.nexolith.fallencrowns.survival.Drink;
import com.nexolith.fallencrowns.survival.Survival;
import com.nexolith.fallencrowns.survival.SurvivalData;
import com.nexolith.fallencrowns.survival.SurvivalSettings;
import com.nexolith.fallencrowns.survival.Wells;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Drinking from your hands, your breath in the cold, and what to wear. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
final class SurvivalClient {

  private static final int BREATH_EVERY = 50;
  private static final int HEART_EVERY = 26;
  private static final int WATER = 0x4FA8F0;
  private static final int WARM = 0xFFA84A;
  private static final int COOL = 0x7FD4FF;

  // Water can't be clicked like a block, so this looks for it itself.
  @SubscribeEvent
  static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
    Player player = Minecraft.getInstance().player;
    if (
      !event.isUseItem() ||
      event.getHand() != InteractionHand.MAIN_HAND ||
      player == null ||
      !Wells.canSip(player)
    ) return;
    PacketDistributor.sendToServer(new SipPayload());
    event.setCanceled(true);
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.isPaused()) return;
    listen(mc.player);
    if (
      mc.player.tickCount % BREATH_EVERY != 0 ||
      mc.player.isUnderWater() ||
      !Survival.of(mc.player).isCold()
    ) return;
    Vec3 look = mc.player.getLookAngle();
    Vec3 mouth = mc.player
      .getEyePosition()
      .add(look.scale(0.5))
      .add(0, -0.2, 0);
    for (int i = 0; i < 3; i++) {
      mc.level.addParticle(
        ParticleTypes.WHITE_SMOKE,
        mouth.x,
        mouth.y,
        mouth.z,
        look.x * 0.04,
        0.01,
        look.z * 0.04
      );
    }
  }

  /** Your own body tells you when it has had enough. */
  private static void listen(LocalPlayer player) {
    if (player.isCreative() || player.isSpectator()) return;
    Body body = Survival.of(player);
    int age = player.tickCount;
    if ((body.isInDanger() || body.water() == 0) && age % HEART_EVERY == 0) {
      player.playSound(ModSounds.HEART.get(), 0.8F, 1);
    }
    if (age % 100 != 0 || player.getRandom().nextInt(3) != 0) return;
    if (body.isFreezing()) player.playSound(ModSounds.SHIVER.get(), 0.6F, 1);
    if (body.isOverheating()) player.playSound(ModSounds.PANT.get(), 0.6F, 1);
  }

  @SubscribeEvent
  static void onTooltip(ItemTooltipEvent event) {
    if (event.getEntity() == null) return;
    ItemStack stack = event.getItemStack();
    List<Component> lines = event.getToolTip();
    Clothing clothing = SurvivalData.clothing(stack);
    if (clothing != null) {
      if (clothing.warm() > 0 && SurvivalSettings.COLD.get()) {
        lines.add(line("warm", number(clothing.warm()), WARM));
      }
      if (clothing.cool() > 0 && SurvivalSettings.HEAT.get()) {
        lines.add(line("cool", number(clothing.cool()), COOL));
      }
    }
    Drink drink = SurvivalData.drink(stack);
    if (drink == null) return;
    if (drink.water() > 0 && SurvivalSettings.THIRST.get()) {
      lines.add(line("drink", number(drink.water() / 2F), WATER));
    }
    if (drink.warmed() > 0 && SurvivalSettings.COLD.get()) {
      lines.add(line("warmed", time(drink.warmed()), WARM));
    }
    if (drink.refreshed() > 0 && SurvivalSettings.HEAT.get()) {
      lines.add(line("refreshed", time(drink.refreshed()), COOL));
    }
  }

  private static String time(int seconds) {
    return String.format("%d:%02d", seconds / 60, seconds % 60);
  }

  /** 2 and not 2.0, but 2.5 */
  private static String number(float number) {
    return number == (int) number
      ? String.valueOf((int) number)
      : String.valueOf(number);
  }

  private static Component line(String key, String amount, int color) {
    return Component.translatable("tooltip.fallencrowns." + key, amount)
      .withStyle(ChatFormatting.ITALIC)
      .withColor(color);
  }

  private SurvivalClient() {}
}
