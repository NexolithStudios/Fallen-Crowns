package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: how much stamina is used up, and since when. */
public record StaminaPayload(
  float used,
  long time
) implements CustomPacketPayload {
  public static final Type<StaminaPayload> TYPE = new Type<>(
    FallenCrowns.id("stamina")
  );

  public static final StreamCodec<FriendlyByteBuf, StaminaPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.FLOAT,
      StaminaPayload::used,
      ByteBufCodecs.VAR_LONG,
      StaminaPayload::time,
      StaminaPayload::new
    );

  @Override
  public Type<StaminaPayload> type() {
    return TYPE;
  }
}
