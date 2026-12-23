package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class FireBomb extends ThrowableItemProjectile {

  public FireBomb(EntityType<? extends FireBomb> type, Level level) {
    super(type, level);
  }

  public FireBomb(Level level, LivingEntity owner) {
    super(ModEntities.FIRE_BOMB.get(), owner, level);
  }

  @Override
  protected Item getDefaultItem() {
    return ModItems.get("fire_bomb");
  }

  @Override
  protected void onHit(HitResult result) {
    super.onHit(result);
    if (level().isClientSide) return;
    LivingEntity owner =
      getOwner() instanceof LivingEntity thrower ? thrower : null;
    SpellEntity.place(
      level(),
      Spell.FLAME_PILLAR,
      Realm.EMBER,
      owner,
      SpellEntity.ground(level(), result.getLocation().add(0, 0.5, 0)),
      4
    );
    discard();
  }
}
