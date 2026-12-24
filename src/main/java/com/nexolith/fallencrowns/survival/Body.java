package com.nexolith.fallencrowns.survival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * How a hero feels right now.
 *
 * @param water from 0 to 20, two for every drop on the screen
 * @param dry how much of the next one is already used up, from 0 to 1
 * @param warmth from -10, frozen, to 10, cooked. Everybody likes 0.
 */
public record Body(int water, float dry, float warmth) {
  public static final int MAX_WATER = 20;
  public static final float LIMIT = 10;

  /** From here on it bothers you, from there on it hurts. */
  static final float UNPLEASANT = 4;
  static final float BAD = 7;
  static final float DANGEROUS = 9;

  /** Three drops are left. */
  private static final int THIRSTY = 6;

  static final Body FRESH = new Body(MAX_WATER, 0, 0);

  static final Codec<Body> CODEC = RecordCodecBuilder.create(body ->
    body
      .group(
        Codec.intRange(0, MAX_WATER).fieldOf("water").forGetter(Body::water),
        Codec.FLOAT.fieldOf("dry").forGetter(Body::dry),
        Codec.FLOAT.fieldOf("warmth").forGetter(Body::warmth)
      )
      .apply(body, Body::new)
  );

  // The client has no use for the part that is already dry.
  static final StreamCodec<ByteBuf, Body> STREAM_CODEC = StreamCodec.composite(
    ByteBufCodecs.VAR_INT,
    Body::water,
    ByteBufCodecs.FLOAT,
    Body::warmth,
    (water, warmth) -> new Body(water, 0, warmth)
  );

  Body drink(int amount) {
    return new Body(Mth.clamp(water + amount, 0, MAX_WATER), dry, warmth);
  }

  /** Every full point takes away half a drop. */
  Body sweat(float amount) {
    float all = dry + amount;
    int points = (int) all;
    return new Body(Math.max(0, water - points), all - points, warmth);
  }

  Body withWarmth(float now) {
    return new Body(water, dry, Mth.clamp(now, -LIMIT, LIMIT));
  }

  public boolean isThirsty() {
    return water <= THIRSTY;
  }

  public boolean isCold() {
    return warmth <= -UNPLEASANT;
  }

  public boolean isHot() {
    return warmth >= UNPLEASANT;
  }

  public boolean isFreezing() {
    return warmth <= -BAD;
  }

  public boolean isOverheating() {
    return warmth >= BAD;
  }

  public boolean isInDanger() {
    return Math.abs(warmth) >= DANGEROUS;
  }
}
