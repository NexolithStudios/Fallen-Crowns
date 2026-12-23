package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import net.minecraft.world.item.Tier;
import org.jetbrains.annotations.Nullable;

public class GreatswordItem extends WeaponItem {

  public GreatswordItem(
    Tier tier,
    @Nullable Realm realm,
    Properties properties
  ) {
    super(WeaponType.GREATSWORD, tier, realm, properties);
  }
}
