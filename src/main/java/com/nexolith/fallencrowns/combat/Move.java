package com.nexolith.fallencrowns.combat;

/**
 * Every weapon move: animation, length, when the next one may start, reach, arc,
 * damage (times the weapon's own), poise damage, stamina and the ticks it hits on.
 */
public enum Move {
  NONE("", 0, 0, 0, 0, 0, 0, 0),

  SWORD_SLASH_1("sword_slash_1", 12, 9, 3.0F, 110, 1, 4, 0, 5),
  SWORD_SLASH_2("sword_slash_2", 12, 9, 3.0F, 110, 1, 4, 0, 4),
  SWORD_CHARGE("", Integer.MAX_VALUE, 16, 0, 0, 0, 0, 0),
  SWORD_FINISHER("sword_finisher", 17, 14, 3.3F, 100, 1.9F, 10, 20, 8),

  DAGGER_STAB("dagger_stab", 8, 6, 2.6F, 70, 1, 2, 0, 3),
  DAGGER_FLURRY("dagger_flurry", 19, 16, 2.8F, 80, 0.75F, 3, 25, 2, 6, 9, 12),

  GREATSWORD_SLASH_1("greatsword_slash_1", 19, 15, 3.5F, 130, 1, 8, 0, 10),
  GREATSWORD_SLASH_2("greatsword_slash_2", 19, 15, 3.5F, 130, 1, 8, 0, 9),
  GREATSWORD_OVERHEAD("greatsword_overhead", 24, 20, 3.8F, 60, 1.5F, 14, 0, 12),
  GREATSWORD_CHARGE("greatsword_charge", Integer.MAX_VALUE, 20, 0, 0, 0, 0, 0),
  GREATSWORD_SPIN(
    "greatsword_charged_spin",
    25,
    22,
    3.8F,
    360,
    0.7F,
    6,
    30,
    2,
    6,
    10
  ),

  SPEAR_THRUST_1("spear_thrust_1", 13, 10, 4.4F, 40, 1, 5, 0, 5),
  SPEAR_THRUST_2("spear_thrust_2", 14, 11, 4.4F, 40, 1, 5, 0, 6),
  SPEAR_SWEEP("spear_sweep", 19, 15, 4.0F, 170, 0.9F, 6, 0, 8),
  SPEAR_CHARGE("spear_idle", Integer.MAX_VALUE, 16, 0, 0, 0, 0, 0),
  SPEAR_DASH("spear_dash", 18, 16, 4.4F, 60, 1.8F, 12, 30, 7),

  AXE_CHOP("axe_chop", 19, 16, 3.2F, 80, 1.1F, 9, 0, 9),
  AXE_WHIRL("axe_whirl", 26, 22, 3.5F, 360, 0.8F, 7, 35, 6, 10, 14),
  HAMMER_SWEEP("hammer_sweep", 22, 18, 3.3F, 140, 1, 12, 0, 10),
  HAMMER_SLAM("hammer_slam", 27, 24, 4.2F, 200, 1.8F, 26, 35, 14),
  SCYTHE_REAP("scythe_reap", 21, 17, 4.0F, 200, 1.1F, 8, 0, 9),
  HEAVY_CHARGE("greatsword_charge", Integer.MAX_VALUE, 20, 0, 0, 0, 0, 0),

  SHIELD_BASH("shield_bash", 12, 12, 2.8F, 100, 0, 14, 20, 4),

  /** The art of the blade path. Works with every weapon. */
  WHIRLWIND(
    "art_whirlwind",
    50,
    48,
    3.8F,
    360,
    0.55F,
    5,
    0,
    5,
    11,
    17,
    23,
    29,
    35,
    41
  );

  public final String animation;
  public final int length;
  public final int next;
  final float range;
  final float arc;
  final float damage;
  final float poise;
  final float stamina;
  private final int[] hits;

  Move(
    String animation,
    int length,
    int next,
    float range,
    float arc,
    float damage,
    float poise,
    float stamina,
    int... hits
  ) {
    this.animation = animation;
    this.length = length;
    this.next = next;
    this.range = range;
    this.arc = arc;
    this.damage = damage;
    this.poise = poise;
    this.stamina = stamina;
    this.hits = hits;
  }

  /** A charge is held until the button is released. */
  public boolean isCharge() {
    return length == Integer.MAX_VALUE;
  }

  /** The heavy move that comes after a full charge. */
  public boolean isCharged() {
    return stamina > 0 && this != SHIELD_BASH;
  }

  /** The ones that hit hard also sound like it. */
  boolean isHeavy() {
    return poise >= 6;
  }

  /** How fast you can still walk. */
  public float walkSpeed() {
    return this == WHIRLWIND ? 0.9F : 0.4F;
  }

  /** The spear rushes forward during these ticks. */
  public boolean dashesAt(int tick) {
    return this == SPEAR_DASH && tick >= 3 && tick <= 10;
  }

  boolean hitsAt(int tick) {
    for (int hit : hits) if (hit == tick) return true;
    return false;
  }

  boolean isFirstHit(int tick) {
    return hits.length > 0 && hits[0] == tick;
  }
}
