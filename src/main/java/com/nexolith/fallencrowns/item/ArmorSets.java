package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Armor values, and what a full set does. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class ArmorSets {

  public static final DeferredRegister<ArmorMaterial> MATERIALS =
    DeferredRegister.create(Registries.ARMOR_MATERIAL, FallenCrowns.MOD_ID);

  static final String WAYFARER = "wayfarer";
  static final String CROWNFORGED = "crownforged";

  /** How long the light of the First King needs before it saves you again. */
  private static final int DAWN_TICKS = 6000;

  private static final Map<
    String,
    DeferredHolder<ArmorMaterial, ArmorMaterial>
  > SETS = new HashMap<>();

  static {
    register(
      WAYFARER,
      new int[] { 2, 5, 4, 2 },
      12,
      SoundEvents.ARMOR_EQUIP_LEATHER,
      () -> Ingredient.of(Items.LEATHER),
      0,
      0
    );
    for (Realm realm : Realm.values()) {
      int extra = realm.tier() / 3;
      register(
        realm.metal,
        new int[] { 3, 7 + extra, 5 + extra, 3 },
        10 + realm.tier(),
        SoundEvents.ARMOR_EQUIP_NETHERITE,
        () -> Ingredient.of(ModItems.get(realm.metal + "_ingot")),
        0.5F + realm.tier() * 0.4F,
        realm.tier() * 0.015F
      );
    }
    register(
      CROWNFORGED,
      new int[] { 4, 10, 8, 4 },
      22,
      SoundEvents.ARMOR_EQUIP_NETHERITE,
      () -> Ingredient.of(ModItems.get("crownlight")),
      4.5F,
      0.13F
    );
  }

  static Holder<ArmorMaterial> of(String set) {
    return SETS.get(set);
  }

  private static void register(
    String name,
    int[] defense,
    int enchanting,
    Holder<SoundEvent> sound,
    Supplier<Ingredient> repair,
    float toughness,
    float knockback
  ) {
    Supplier<ArmorMaterial> material = () -> {
      EnumMap<ArmorItem.Type, Integer> points = new EnumMap<>(
        ArmorItem.Type.class
      );
      points.put(ArmorItem.Type.HELMET, defense[0]);
      points.put(ArmorItem.Type.CHESTPLATE, defense[1]);
      points.put(ArmorItem.Type.LEGGINGS, defense[2]);
      points.put(ArmorItem.Type.BOOTS, defense[3]);
      points.put(ArmorItem.Type.BODY, defense[1]);
      return new ArmorMaterial(
        points,
        enchanting,
        sound,
        repair,
        List.of(new ArmorMaterial.Layer(FallenCrowns.id(name))),
        toughness,
        knockback
      );
    };
    SETS.put(name, MATERIALS.register(name, material));
  }

  /** What somebody wears from head to toe, or null. */
  @Nullable
  private static String worn(LivingEntity wearer) {
    String set = null;
    for (EquipmentSlot slot : List.of(
      EquipmentSlot.HEAD,
      EquipmentSlot.CHEST,
      EquipmentSlot.LEGS,
      EquipmentSlot.FEET
    )) {
      Item item = wearer.getItemBySlot(slot).getItem();
      if (item instanceof EightfoldCrownItem) continue;
      String piece = switch (item) {
        case RealmArmorItem armor -> armor.set;
        // A crown counts as the helmet of its realm.
        case CrownItem crown -> crown.realm.metal;
        default -> null;
      };
      if (piece == null || (set != null && !set.equals(piece))) return null;
      set = piece;
    }
    return set;
  }

  /** The realm of a complete set, or null. */
  @Nullable
  public static Realm fullSet(LivingEntity wearer) {
    String set = worn(wearer);
    for (Realm realm : Realm.values()) {
      if (realm.metal.equals(set)) return realm;
    }
    return null;
  }

  // The crownforged set: once in a while its light brings you back.
  @SubscribeEvent
  static void onDeath(LivingDeathEvent event) {
    if (
      !(event.getEntity() instanceof ServerPlayer hero) ||
      event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) ||
      !CROWNFORGED.equals(worn(hero))
    ) return;
    Item light = hero.getItemBySlot(EquipmentSlot.CHEST).getItem();
    if (hero.getCooldowns().isOnCooldown(light)) return;
    event.setCanceled(true);
    hero.getCooldowns().addCooldown(light, DAWN_TICKS);
    hero.setHealth(hero.getMaxHealth() / 2);
    hero.clearFire();
    hero.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 3));
    hero.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
    SpellEntity.show(Spell.SHOCKWAVE, Realm.SUN, hero, hero.position());
    hero
      .level()
      .playSound(
        null,
        hero.blockPosition(),
        SoundEvents.TOTEM_USE,
        SoundSource.PLAYERS,
        1,
        1.2F
      );
    for (LivingEntity enemy : hero
      .level()
      .getEntitiesOfClass(
        LivingEntity.class,
        hero.getBoundingBox().inflate(6),
        enemy -> enemy instanceof Enemy
      )) {
      enemy.knockback(
        1.6,
        hero.getX() - enemy.getX(),
        hero.getZ() - enemy.getZ()
      );
      enemy.hurtMarked = true;
    }
  }

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    Player player = event.getEntity();
    if (player.level().isClientSide || player.tickCount % 20 != 0) return;
    Realm set = fullSet(player);
    if (set == null) return;
    switch (set) {
      case HOLD -> give(player, MobEffects.DAMAGE_RESISTANCE);
      case EMBER -> give(player, MobEffects.FIRE_RESISTANCE);
      case TIDE -> {
        give(player, MobEffects.WATER_BREATHING);
        if (player.isInWater()) give(player, MobEffects.DOLPHINS_GRACE);
      }
      case FROST -> {
        player.setTicksFrozen(0);
        player.removeEffect(ModEffects.FROSTBITE);
        give(player, MobEffects.DAMAGE_RESISTANCE);
      }
      case BRIAR -> {
        if (player.tickCount % 60 == 0) player.heal(1);
      }
      case SUN -> {
        if (player.level().isDay()) give(player, MobEffects.DAMAGE_BOOST);
      }
      case STORM -> {
        give(player, MobEffects.MOVEMENT_SPEED);
        give(player, MobEffects.JUMP);
      }
      case VOID -> {
        give(player, MobEffects.NIGHT_VISION);
        give(player, MobEffects.DAMAGE_BOOST);
      }
    }
  }

  // Night vision flickers when it runs low, so everything lasts a while.
  private static void give(Player player, Holder<MobEffect> effect) {
    player.addEffect(new MobEffectInstance(effect, 300, 0, true, false, true));
  }

  private ArmorSets() {}
}
