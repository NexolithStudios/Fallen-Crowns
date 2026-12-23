package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Move;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public enum WeaponType {
  SWORD(
    4,
    -2.2F,
    0,
    Move.SWORD_CHARGE,
    Move.SWORD_FINISHER,
    Move.SWORD_SLASH_1,
    Move.SWORD_SLASH_2
  ),
  GREATSWORD(
    7,
    -3.2F,
    0.5,
    Move.GREATSWORD_CHARGE,
    Move.GREATSWORD_SPIN,
    Move.GREATSWORD_SLASH_1,
    Move.GREATSWORD_SLASH_2,
    Move.GREATSWORD_OVERHEAD
  ),
  DAGGER(
    2,
    -1.4F,
    -0.5,
    Move.SWORD_CHARGE,
    Move.DAGGER_FLURRY,
    Move.DAGGER_STAB
  ),
  SPEAR(
    4,
    -2.6F,
    1.5,
    Move.SPEAR_CHARGE,
    Move.SPEAR_DASH,
    Move.SPEAR_THRUST_1,
    Move.SPEAR_THRUST_2,
    Move.SPEAR_SWEEP
  ),
  BATTLEAXE(8, -3.1F, 0, Move.HEAVY_CHARGE, Move.AXE_WHIRL, Move.AXE_CHOP),
  WARHAMMER(
    9,
    -3.3F,
    0,
    Move.HEAVY_CHARGE,
    Move.HAMMER_SLAM,
    Move.HAMMER_SWEEP
  ),
  SCYTHE(7, -3.0F, 0.8, Move.HEAVY_CHARGE, Move.AXE_WHIRL, Move.SCYTHE_REAP);

  private final int damage;
  private final float speed;
  private final double reach;
  final Move charge;
  final Move charged;
  final List<Move> combo;

  WeaponType(
    int damage,
    float speed,
    double reach,
    Move charge,
    Move charged,
    Move... combo
  ) {
    this.damage = damage;
    this.speed = speed;
    this.reach = reach;
    this.charge = charge;
    this.charged = charged;
    this.combo = List.of(combo);
  }

  ItemAttributeModifiers attributes(Tier tier) {
    ItemAttributeModifiers base = SwordItem.createAttributes(
      tier,
      damage,
      speed
    );
    if (reach == 0) return base;
    return base.withModifierAdded(
      Attributes.ENTITY_INTERACTION_RANGE,
      new AttributeModifier(
        FallenCrowns.id("weapon_reach"),
        reach,
        AttributeModifier.Operation.ADD_VALUE
      ),
      EquipmentSlotGroup.MAINHAND
    );
  }
}
