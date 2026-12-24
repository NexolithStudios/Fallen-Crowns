package com.nexolith.fallencrowns;

import com.mojang.serialization.Codec;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.effect.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** The eight fallen realms, from easiest to hardest. */
public enum Realm implements StringRepresentable {
  // @formatter:off
  HOLD("hold", "hold", "kingsteel", "crown_fallen", "fallen_king", "fallen_hold", 0xD8B04A),
  EMBER("ember", "ember", "cindersteel", "crown_ashen", "ashen_dragon", "ashen_forge", 0xFF7A1A),
  TIDE("tide", "tide", "tidesilver", "crown_drowned", "drowned_queen", "sunken_palace", 0x35D6C0),
  FROST("frost", "frost", "rimesteel", "crown_winter", "winter_king", "winterkeep", 0x9BD8FF),
  BRIAR("briar", "briar", "thornsteel", "crown_briar", "briar_queen", "briar_court", 0xE0559A),
  SUN("sun", "sun", "sunsteel", "crown_sun", "sun_tyrant", "sunken_tomb", 0xFFD34D),
  STORM("storm", "storm", "stormsteel", "crown_storm", "storm_gryphon", "stormspire", 0xF3F06A),
  VOID("void", "hollow", "voidsteel", "crown_hollow", "hollow_sovereign", "hollow_throne", 0xC65BFF);

  // @formatter:on

  public static final Codec<Realm> CODEC = StringRepresentable.fromEnum(
    Realm::values
  );

  public final String id;
  public final String blocks; // what its bricks and chest are called
  public final String metal;
  public final String crown;
  public final String boss;
  public final String castle;
  public final int color;

  Realm(
    String id,
    String blocks,
    String metal,
    String crown,
    String boss,
    String castle,
    int color
  ) {
    this.id = id;
    this.blocks = blocks;
    this.metal = metal;
    this.crown = crown;
    this.boss = boss;
    this.castle = castle;
    this.color = color;
  }

  @Override
  public String getSerializedName() {
    return id;
  }

  public static Realm byIndex(int index) {
    return values()[Math.floorMod(index, values().length)];
  }

  /** The color of its lamps, its spire and its light behind the First King. */
  public int light() {
    return switch (this) {
      case HOLD -> 0x86C4FF;
      case BRIAR -> 0xA4E65E;
      default -> color;
    };
  }

  /** 1 for the Hold up to 8 for the Hollow. */
  public int tier() {
    return ordinal() + 1;
  }

  /** From which level on heroes can hold their own against this realm. */
  public int level() {
    return tier() * 6 - 5;
  }

  /** What this realm's metal and magic do to whoever they hit. */
  public void strike(LivingEntity target, int strength) {
    strike(target, strength, 1);
  }

  /** The same, but it lasts that many times as long. */
  public void strike(LivingEntity target, int strength, float longer) {
    float power = strength * longer;
    switch (this) {
      case HOLD -> Stagger.hit(target, 3 * power);
      case EMBER -> target.igniteForSeconds(2 * power);
      case TIDE -> affect(target, ModEffects.DROWNING_CURSE, 3 * power);
      case FROST -> affect(target, ModEffects.FROSTBITE, 3 * power);
      case BRIAR -> affect(target, ModEffects.BLEEDING, 3 * power);
      case SUN -> affect(target, ModEffects.BURNING_CURSE, 3 * power);
      case STORM -> affect(target, ModEffects.SHOCKED, 2 * power);
      case VOID -> affect(target, ModEffects.HOLLOWED, 4 * power);
    }
  }

  private static void affect(
    LivingEntity target,
    Holder<MobEffect> effect,
    float seconds
  ) {
    target.addEffect(new MobEffectInstance(effect, Math.round(seconds * 20)));
  }
}
