package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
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

/**
 * The crown of the First King. Crown powers come back faster under it, and it
 * is the missing helmet of every armor set.
 */
public class EightfoldCrownItem extends Item implements Equipable {

  /** How much sooner crown powers are ready again. */
  public static final float FOCUS = 0.35F;

  public EightfoldCrownItem(Properties properties) {
    super(
      properties
        .stacksTo(1)
        .rarity(Rarity.EPIC)
        .fireResistant()
        .attributes(
          ItemAttributeModifiers.builder()
            .add(Attributes.ARMOR, modifier(8), EquipmentSlotGroup.HEAD)
            .add(
              Attributes.ARMOR_TOUGHNESS,
              modifier(4),
              EquipmentSlotGroup.HEAD
            )
            .add(Attributes.MAX_HEALTH, modifier(12), EquipmentSlotGroup.HEAD)
            .build()
        )
    );
  }

  private static AttributeModifier modifier(int amount) {
    return new AttributeModifier(
      FallenCrowns.id("crown"),
      amount,
      Operation.ADD_VALUE
    );
  }

  public static boolean isWorn(LivingEntity hero) {
    return hero.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof
      EightfoldCrownItem;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    return swapWithEquipmentSlot(this, level, player, hand);
  }

  @Override
  public EquipmentSlot getEquipmentSlot() {
    return EquipmentSlot.HEAD;
  }

  @Override
  public Holder<SoundEvent> getEquipSound() {
    return ModSounds.CROWN;
  }

  // Its name has a letter in the color of every realm, again and again.
  @Override
  public Component getName(ItemStack stack) {
    return rainbow(super.getName(stack).getString());
  }

  static Component rainbow(String text) {
    MutableComponent name = Component.empty();
    Realm[] realms = Realm.values();
    for (int i = 0; i < text.length(); i++) {
      name.append(
        Component.literal(text.substring(i, i + 1)).withColor(
          realms[(i / 2) % realms.length].color
        )
      );
    }
    return name;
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
        "tooltip.fallencrowns.eightfold_crown.focus",
        Math.round(FOCUS * 100)
      ).withStyle(ChatFormatting.GOLD)
    );
    lines.add(
      Component.translatable(
        "tooltip.fallencrowns.eightfold_crown.sets"
      ).withStyle(ChatFormatting.GOLD)
    );
  }
}
