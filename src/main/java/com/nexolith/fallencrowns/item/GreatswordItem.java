package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Stagger;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

public class GreatswordItem extends SwordItem {
  private static final float POISE_DAMAGE = 10.0F;

  public GreatswordItem(Tier tier) {
    super(
      tier,
      new Item.Properties().attributes(
        SwordItem.createAttributes(tier, 7, -3.2F).withModifierAdded(
          Attributes.ENTITY_INTERACTION_RANGE,
          new AttributeModifier(
            FallenCrowns.id("greatsword_reach"),
            0.5,
            AttributeModifier.Operation.ADD_VALUE
          ),
          EquipmentSlotGroup.MAINHAND
        )
      )
    );
  }

  @Override
  public boolean hurtEnemy(
    ItemStack stack,
    LivingEntity target,
    LivingEntity attacker
  ) {
    if (
      attacker instanceof Player player && player.getData(Stagger.CHARGED_SWING)
    ) {
      Stagger.hit(target, POISE_DAMAGE);
    }
    return super.hurtEnemy(stack, target, attacker);
  }
}
