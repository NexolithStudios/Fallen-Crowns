package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a new age of the world begins. */
public record AgePayload(int age) implements CustomPacketPayload {
  public static final Type<AgePayload> TYPE = new Type<>(
    FallenCrowns.id("age")
  );

  public static final StreamCodec<FriendlyByteBuf, AgePayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      AgePayload::age,
      AgePayload::new
    );

  @Override
  public Type<AgePayload> type() {
    return TYPE;
  }
}
