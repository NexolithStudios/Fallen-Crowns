package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.RealmArrow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class RealmArrowItem extends ArrowItem {

  @Nullable
  private final Realm realm;

  public RealmArrowItem(@Nullable Realm realm, Properties properties) {
    super(properties);
    this.realm = realm;
  }

  @Override
  public AbstractArrow createArrow(
    Level level,
    ItemStack ammo,
    LivingEntity shooter,
    @Nullable ItemStack weapon
  ) {
    return new RealmArrow(level, shooter, ammo.copyWithCount(1), weapon, realm);
  }
}
