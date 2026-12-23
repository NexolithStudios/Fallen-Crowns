package com.nexolith.fallencrowns.power;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.skill.Path;

/**
 * What can go on the power keys: one for every crown, then one art at the end
 * of every skill path. The numbers are the cooldown in ticks.
 */
public enum Power {
  GROUND_SLAM("ground_slam", 300),
  DRAGON_BREATH("dragon_breath", 400),
  TIDE_CALL("tide_call", 360),
  WINTER_HOWL("winter_howl", 440),
  BRIAR_EMBRACE("briar_embrace", 500),
  SOLAR_JUDGEMENT("solar_judgement", 520),
  STORM_DIVE("storm_dive", 320),
  VOID_STEP("void_step", 160),

  WHIRLWIND("whirlwind", 400),
  BULWARK("bulwark", 700),
  ARROW_RAIN("arrow_rain", 500),
  SHADOWSTEP("shadowstep", 260),
  OVERLOAD("overload", 900),
  BEAST_CALL("beast_call", 1200);

  private static final int CROWNS = Realm.values().length;

  public final String id;
  public final int cooldown;

  Power(String id, int cooldown) {
    this.id = id;
    this.cooldown = cooldown;
  }

  public static Power of(Realm realm) {
    return values()[realm.ordinal()];
  }

  /** Learned from a skill path instead of a crown. */
  public boolean isArt() {
    return ordinal() >= CROWNS;
  }

  public Realm realm() {
    return Realm.byIndex(ordinal());
  }

  public Path path() {
    return Path.values()[ordinal() - CROWNS];
  }

  public int color() {
    return isArt() ? path().color : realm().color;
  }
}
