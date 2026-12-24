package com.nexolith.fallencrowns.survival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a drink or a meal does for the body.
 *
 * @param water half drops
 * @param warmth right away, less than 0 cools
 * @param raw nobody boiled it
 * @param warmed for how many seconds the cold doesn't matter much
 * @param refreshed the same for the heat
 */
public record Drink(
  int water,
  float warmth,
  boolean raw,
  int warmed,
  int refreshed
) {
  static final Codec<Drink> CODEC = RecordCodecBuilder.create(drink ->
    drink
      .group(
        Codec.INT.optionalFieldOf("water", 0).forGetter(Drink::water),
        Codec.FLOAT.optionalFieldOf("warmth", 0F).forGetter(Drink::warmth),
        Codec.BOOL.optionalFieldOf("raw", false).forGetter(Drink::raw),
        Codec.INT.optionalFieldOf("warmed", 0).forGetter(Drink::warmed),
        Codec.INT.optionalFieldOf("refreshed", 0).forGetter(Drink::refreshed)
      )
      .apply(drink, Drink::new)
  );

  /** Straight from a river, a cauldron or a waterskin. */
  public static Drink water(int water, float warmth, boolean raw) {
    return new Drink(water, warmth, raw, 0, 0);
  }

  Drink boiled() {
    return new Drink(water, warmth, false, warmed, refreshed);
  }
}
