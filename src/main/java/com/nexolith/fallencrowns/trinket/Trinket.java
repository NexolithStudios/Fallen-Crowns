package com.nexolith.fallencrowns.trinket;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Bonus.Kind;
import java.util.Locale;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Three trinkets for travelers and three from every realm. Some always give the
 * same bonuses, the others do something special. See TrinketEffects.
 */
public enum Trinket {
  // @formatter:off
  WAYFARER_RING(Slot.RING, null, Map.of(Bonus.STAMINA, 10)),
  WAYFARER_AMULET(Slot.AMULET, null, Map.of(Bonus.FORTUNE, 10)),
  WAYFARER_CLOAK(Slot.CLOAK, null, Map.of(Bonus.STAMINA, 8, Bonus.HEALTH, 2)),
  DRAGONSCALE_CLOAK(Slot.CLOAK, null, Map.of(Bonus.WARD, 8, Bonus.HEALTH, 6)),

  HOLD_RING(Slot.RING, Realm.HOLD, Map.of(Bonus.WARD, 4)),
  HOLD_AMULET(Slot.AMULET, Realm.HOLD, Map.of()),
  HOLD_CLOAK(Slot.CLOAK, Realm.HOLD, Map.of(Bonus.HEALTH, 4)),

  EMBER_RING(Slot.RING, Realm.EMBER, Map.of(Bonus.MIGHT, 6)),
  EMBER_AMULET(Slot.AMULET, Realm.EMBER, Map.of()),
  EMBER_CLOAK(Slot.CLOAK, Realm.EMBER, Map.of()),

  TIDE_RING(Slot.RING, Realm.TIDE, Map.of(Bonus.HEALING, 20)),
  TIDE_AMULET(Slot.AMULET, Realm.TIDE, Map.of()),
  TIDE_CLOAK(Slot.CLOAK, Realm.TIDE, Map.of()),

  FROST_RING(Slot.RING, Realm.FROST, Map.of(Bonus.PRECISION, 6)),
  FROST_AMULET(Slot.AMULET, Realm.FROST, Map.of()),
  FROST_CLOAK(Slot.CLOAK, Realm.FROST, Map.of(Bonus.WARD, 5)),

  BRIAR_RING(Slot.RING, Realm.BRIAR, Map.of(Bonus.LEECH, 4)),
  BRIAR_AMULET(Slot.AMULET, Realm.BRIAR, Map.of()),
  BRIAR_CLOAK(Slot.CLOAK, Realm.BRIAR, Map.of(Bonus.THORNS, 3)),

  SUN_RING(Slot.RING, Realm.SUN, Map.of(Bonus.MAGIC, 15)),
  SUN_AMULET(Slot.AMULET, Realm.SUN, Map.of()),
  SUN_CLOAK(Slot.CLOAK, Realm.SUN, Map.of()),

  STORM_RING(Slot.RING, Realm.STORM, Map.of(Bonus.SPEED, 8)),
  STORM_AMULET(Slot.AMULET, Realm.STORM, Map.of()),
  STORM_CLOAK(Slot.CLOAK, Realm.STORM, Map.of()),

  VOID_RING(Slot.RING, Realm.VOID, Map.of(Bonus.CRUELTY, 40)),
  VOID_AMULET(Slot.AMULET, Realm.VOID, Map.of()),
  VOID_CLOAK(Slot.CLOAK, Realm.VOID, Map.of());

  // @formatter:on

  public enum Slot {
    RING(Kind.RING),
    AMULET(Kind.AMULET),
    CLOAK(Kind.CLOAK);

    public final String id = name().toLowerCase(Locale.ROOT);
    public final Kind kind;

    Slot(Kind kind) {
      this.kind = kind;
    }
  }

  public final String id = name().toLowerCase(Locale.ROOT);
  public final Slot slot;

  /** Null for the ones that travelers wear. */
  @Nullable
  public final Realm realm;

  public final Map<Bonus, Integer> always;

  Trinket(Slot slot, @Nullable Realm realm, Map<Bonus, Integer> always) {
    this.slot = slot;
    this.realm = realm;
    this.always = always;
  }

  public int always(Bonus bonus) {
    return always.getOrDefault(bonus, 0);
  }
}
