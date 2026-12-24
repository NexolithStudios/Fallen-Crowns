package com.nexolith.fallencrowns.survival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** How well a piece of clothing keeps the cold and the heat away. */
public record Clothing(float warm, float cool) {
  static final Clothing NONE = new Clothing(0, 0);

  static final Codec<Clothing> CODEC = RecordCodecBuilder.create(clothing ->
    clothing
      .group(
        Codec.FLOAT.optionalFieldOf("warm", 0F).forGetter(Clothing::warm),
        Codec.FLOAT.optionalFieldOf("cool", 0F).forGetter(Clothing::cool)
      )
      .apply(clothing, Clothing::new)
  );

  Clothing and(Clothing other) {
    return new Clothing(warm + other.warm, cool + other.cool);
  }
}
