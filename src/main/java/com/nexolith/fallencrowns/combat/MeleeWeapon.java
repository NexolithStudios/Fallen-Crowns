package com.nexolith.fallencrowns.combat;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** A weapon that uses its own moves instead of the normal attack. */
public interface MeleeWeapon {
  /** Clicking goes through these in order. */
  List<Move> combo();

  /** The pose while the button is held. */
  Move charge();

  /** Released after a full charge. */
  Move charged();

  float bonusDamage(ItemStack stack);

  /** What the weapon does on top of its damage. */
  void strike(ItemStack stack, LivingEntity target, Move move);
}
