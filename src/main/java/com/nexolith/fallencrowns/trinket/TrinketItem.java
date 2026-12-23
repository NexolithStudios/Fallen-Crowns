package com.nexolith.fallencrowns.trinket;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A ring, an amulet or a cloak. Right click puts it on. */
public class TrinketItem extends Item {

  public final Trinket trinket;

  public TrinketItem(Trinket trinket, Properties properties) {
    super(properties.stacksTo(1));
    this.trinket = trinket;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    if (!(player instanceof ServerPlayer wearer)) {
      return InteractionResultHolder.success(stack);
    }
    ItemStack old = Trinkets.wear(wearer, stack.copy());
    level.playSound(
      null,
      player.blockPosition(),
      trinket.slot == Trinket.Slot.CLOAK
        ? SoundEvents.ARMOR_EQUIP_LEATHER.value()
        : SoundEvents.ARMOR_EQUIP_CHAIN.value(),
      player.getSoundSource(),
      1,
      1.2F
    );
    return InteractionResultHolder.success(old);
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(
      Component.translatable(
        "tooltip.fallencrowns.slot." + trinket.slot.id
      ).withStyle(ChatFormatting.DARK_GRAY)
    );
    int color = trinket.realm == null ? 0xD9C7A3 : trinket.realm.color;
    trinket.always.forEach((bonus, amount) ->
      lines.add(bonus.line(amount).withColor(color))
    );
    if (TrinketEffects.isSpecial(trinket)) {
      lines.add(
        Component.translatable(
          "item.fallencrowns." + trinket.id + ".desc"
        ).withColor(color)
      );
    }
  }
}
