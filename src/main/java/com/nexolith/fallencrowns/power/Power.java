package com.nexolith.fallencrowns.power;

import com.nexolith.fallencrowns.Realm;

/** One power per crown. The numbers are the cooldown in ticks. */
public enum Power {
  GROUND_SLAM("ground_slam", 300),
  DRAGON_BREATH("dragon_breath", 400),
  TIDE_CALL("tide_call", 360),
  WINTER_HOWL("winter_howl", 440),
  BRIAR_EMBRACE("briar_embrace", 500),
  SOLAR_JUDGEMENT("solar_judgement", 520),
  STORM_DIVE("storm_dive", 320),
  VOID_STEP("void_step", 160);

  public final String id;
  public final int cooldown;

  Power(String id, int cooldown) {
    this.id = id;
    this.cooldown = cooldown;
  }

  public static Power of(Realm realm) {
    return values()[realm.ordinal()];
  }

  public Realm realm() {
    return Realm.byIndex(ordinal());
  }
}
