package com.nexolith.fallencrowns.magic;

import com.nexolith.fallencrowns.Realm;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Every spell. Each one runs through a start, a middle and an end, with an
 * animation for each. Reach is the speed of bolts and the radius of the rest.
 */
public enum Spell {
  SPECTRAL_BLADE(Realm.HOLD, Kind.BOLT, 1.5F, 6, 0),
  ROYAL_BULWARK(
    Realm.HOLD,
    Kind.BULWARK,
    1.4F,
    0,
    600,
    "deploy",
    16,
    "idle",
    200,
    "break",
    12
  ),
  KINGS_FALL(Realm.HOLD, Kind.BURST, 3, 12, 160, "", 0, "", 0, "erupt", 32),

  EMBER_BOLT(Realm.EMBER, Kind.BOLT, 1.2F, 7, 0),
  FLAME_PILLAR(
    Realm.EMBER,
    Kind.FIELD,
    1.6F,
    4,
    140,
    "erupt",
    12,
    "idle",
    80,
    "end",
    10
  ),
  METEOR(Realm.EMBER, Kind.METEOR, 4, 20, 260, "", 0, "fall", 60, "impact", 16),

  WATER_ORB(Realm.TIDE, Kind.BOLT, 1.0F, 7, 0),
  TIDAL_WAVE(
    Realm.TIDE,
    Kind.WAVE,
    1.8F,
    12,
    180,
    "rise",
    14,
    "roll",
    45,
    "crash",
    18
  ),
  ABYSS_TENTACLE(
    Realm.TIDE,
    Kind.SLAMMER,
    3,
    9,
    240,
    "emerge",
    18,
    "slam",
    104,
    "retract",
    16
  ),

  ICE_LANCE(Realm.FROST, Kind.BOLT, 1.8F, 8, 0),
  FROST_NOVA(Realm.FROST, Kind.BURST, 4, 12, 180, "", 0, "", 0, "erupt", 36),
  ICE_TOMB(
    Realm.FROST,
    Kind.TOMB,
    1.4F,
    14,
    260,
    "form",
    10,
    "idle",
    50,
    "shatter",
    12
  ),

  THORN_BOLT(Realm.BRIAR, Kind.BOLT, 1.7F, 8, 0),
  ROOT_SNARE(
    Realm.BRIAR,
    Kind.TOMB,
    2,
    8,
    180,
    "erupt",
    14,
    "hold",
    60,
    "release",
    16
  ),
  HEALING_BLOOM(
    Realm.BRIAR,
    Kind.BLOOM,
    4,
    0,
    500,
    "bloom",
    20,
    "idle",
    140,
    "wither",
    20
  ),

  SUN_DISC(Realm.SUN, Kind.BOLT, 1.3F, 9, 0),
  SUNBEAM(
    Realm.SUN,
    Kind.FIELD,
    2,
    6,
    200,
    "telegraph",
    24,
    "idle",
    50,
    "end",
    8
  ),
  SAND_VORTEX(
    Realm.SUN,
    Kind.VORTEX,
    6,
    3,
    260,
    "spawn",
    14,
    "idle",
    90,
    "end",
    14
  ),

  LIGHTNING_SPEAR(Realm.STORM, Kind.BOLT, 2.4F, 10, 0),
  STORM_CLOUD(
    Realm.STORM,
    Kind.CLOUD,
    6,
    8,
    300,
    "form",
    16,
    "idle",
    160,
    "end",
    14
  ),
  THUNDER_STRIKE(
    Realm.STORM,
    Kind.BURST,
    2.8F,
    16,
    160,
    "telegraph",
    20,
    "",
    0,
    "strike",
    14
  ),

  VOID_ORB(Realm.VOID, Kind.BOLT, 0.7F, 12, 0),
  RIFT_GATE(
    Realm.VOID,
    Kind.RIFT,
    1.2F,
    0,
    400,
    "open",
    18,
    "idle",
    160,
    "close",
    12
  ),
  VOID_HAND(
    Realm.VOID,
    Kind.SLAMMER,
    3.2F,
    14,
    260,
    "emerge",
    16,
    "slam",
    72,
    "retract",
    14
  ),

  BLADE_WAVE(null, Kind.BOLT, 1.1F, 8, 0),
  SHOCKWAVE(null, Kind.VISUAL, 3, 0, 0, "", 0, "", 0, "burst", 19),
  MAGIC_CIRCLE(null, Kind.VISUAL, 2, 0, 0, "open", 12, "idle", 20, "burst", 10);

  public enum Kind {
    BOLT,
    BURST,
    FIELD,
    METEOR,
    WAVE,
    SLAMMER,
    TOMB,
    BLOOM,
    VORTEX,
    CLOUD,
    RIFT,
    BULWARK,
    VISUAL,
  }

  public final String id = name().toLowerCase(Locale.ROOT);

  /** Null for the ones every realm uses in its own color. */
  @Nullable
  public final Realm realm;

  public final Kind kind;
  public final float reach;
  public final float damage;
  public final int cooldown;
  final String start;
  final int startTicks;
  final String middle;
  final int middleTicks;
  final String end;
  final int endTicks;

  Spell(
    @Nullable Realm realm,
    Kind kind,
    float speed,
    float damage,
    int cooldown
  ) {
    this(realm, kind, speed, damage, cooldown, "", 0, "fly", 60, "impact", 8);
  }

  Spell(
    @Nullable Realm realm,
    Kind kind,
    float reach,
    float damage,
    int cooldown,
    String start,
    int startTicks,
    String middle,
    int middleTicks,
    String end,
    int endTicks
  ) {
    this.realm = realm;
    this.kind = kind;
    this.reach = reach;
    this.damage = damage;
    this.cooldown = cooldown;
    this.start = start;
    this.startTicks = startTicks;
    this.middle = middle;
    this.middleTicks = middleTicks;
    this.end = end;
    this.endTicks = endTicks;
  }

  /** What the realm's staff shoots. */
  public static Spell bolt(Realm realm) {
    return of(realm).getFirst();
  }

  /** The two spells in the realm's tome. */
  public static List<Spell> pages(Realm realm) {
    return of(realm).subList(1, 3);
  }

  private static List<Spell> of(Realm realm) {
    List<Spell> bolts = Arrays.stream(values())
      .filter(spell -> spell.realm == realm && spell.kind == Kind.BOLT)
      .toList();
    List<Spell> rest = Arrays.stream(values())
      .filter(spell -> spell.realm == realm && spell.kind != Kind.BOLT)
      .toList();
    return List.of(bolts.getFirst(), rest.get(0), rest.get(1));
  }

  boolean pierces() {
    return this == SUN_DISC || this == BLADE_WAVE;
  }

  float width() {
    return switch (kind) {
      case BOLT -> 0.6F;
      case WAVE -> 2.4F;
      default -> 1.5F;
    };
  }

  float height() {
    return switch (kind) {
      case BOLT -> 0.6F;
      default -> 2;
    };
  }
}
