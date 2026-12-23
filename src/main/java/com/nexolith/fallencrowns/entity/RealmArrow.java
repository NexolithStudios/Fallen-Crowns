package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/** The nine metal arrows. */
public class RealmArrow extends AbstractArrow {

  private static final EntityDataAccessor<Integer> REALM =
    SynchedEntityData.defineId(RealmArrow.class, EntityDataSerializers.INT);

  private static final int RAIN_LIES_FOR = 30;

  private boolean falls;

  public RealmArrow(EntityType<? extends RealmArrow> type, Level level) {
    super(type, level);
  }

  public RealmArrow(
    Level level,
    LivingEntity owner,
    ItemStack ammo,
    @Nullable ItemStack weapon,
    @Nullable Realm realm
  ) {
    super(ModEntities.ARROW.get(), owner, level, ammo, weapon);
    if (realm == null) return;
    entityData.set(REALM, realm.ordinal());
    setBaseDamage(2.5 + realm.tier() * 0.4);
  }

  /** One of many that fall from the sky. Nobody gets to keep them. */
  public static RealmArrow rain(LivingEntity owner, @Nullable Realm realm) {
    String metal = realm == null ? "iron" : realm.metal;
    ItemStack ammo = new ItemStack(ModItems.get(metal + "_arrow"));
    RealmArrow arrow = new RealmArrow(owner.level(), owner, ammo, null, realm);
    arrow.pickup = Pickup.CREATIVE_ONLY;
    arrow.falls = true;
    return arrow;
  }

  @Override
  public void tick() {
    super.tick();
    if (falls && inGroundTime > RAIN_LIES_FOR) discard();
  }

  // Every one of them counts, however close together they come down.
  @Override
  protected void onHitEntity(EntityHitResult hit) {
    if (falls) hit.getEntity().invulnerableTime = 0;
    super.onHitEntity(hit);
  }

  @Nullable
  public Realm realm() {
    int index = entityData.get(REALM);
    return index < 0 ? null : Realm.byIndex(index);
  }

  /** iron, kingsteel, cindersteel... */
  public String metal() {
    Realm realm = realm();
    return realm == null ? "iron" : realm.metal;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(REALM, -1);
  }

  @Override
  protected void doPostHurtEffects(LivingEntity target) {
    super.doPostHurtEffects(target);
    Realm realm = realm();
    if (realm != null) realm.strike(target, 1);
  }

  @Override
  protected ItemStack getDefaultPickupItem() {
    return new ItemStack(ModItems.get("iron_arrow"));
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putInt("Realm", entityData.get(REALM));
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    if (tag.contains("Realm")) entityData.set(REALM, tag.getInt("Realm"));
  }
}
