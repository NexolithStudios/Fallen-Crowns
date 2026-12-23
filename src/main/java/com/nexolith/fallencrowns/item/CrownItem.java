package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/** The first use claims its power. After that it goes on your head. */
public class CrownItem extends Item implements Equipable {

  public final Realm realm;

  public CrownItem(Realm realm, Properties properties) {
    super(
      properties
        .stacksTo(1)
        .rarity(Rarity.EPIC)
        .fireResistant()
        .attributes(
          ItemAttributeModifiers.builder()
            .add(
              Attributes.ARMOR,
              modifier(3 + realm.tier() / 3),
              EquipmentSlotGroup.HEAD
            )
            .add(
              Attributes.MAX_HEALTH,
              modifier(2 + realm.tier() / 2),
              EquipmentSlotGroup.HEAD
            )
            .build()
        )
    );
    this.realm = realm;
  }

  private static AttributeModifier modifier(int amount) {
    return new AttributeModifier(
      FallenCrowns.id("crown"),
      amount,
      Operation.ADD_VALUE
    );
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    if (!Powers.of(player).has(Power.of(realm))) {
      if (player instanceof ServerPlayer server) Powers.claim(server, realm);
      return InteractionResultHolder.consume(stack);
    }
    return swapWithEquipmentSlot(this, level, player, hand);
  }

  @Override
  public EquipmentSlot getEquipmentSlot() {
    return EquipmentSlot.HEAD;
  }

  @Override
  public Holder<SoundEvent> getEquipSound() {
    return SoundEvents.ARMOR_EQUIP_GOLD;
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(
      Component.translatable("tooltip.fallencrowns.crown").withStyle(
        ChatFormatting.GRAY
      )
    );
    lines.add(
      Component.translatable(
        "power.fallencrowns." + Power.of(realm).id
      ).withColor(realm.color)
    );
  }
}
