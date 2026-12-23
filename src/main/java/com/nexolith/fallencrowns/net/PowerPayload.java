package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: use the power in a slot, or put another one there. */
public record PowerPayload(int slot, int power) implements CustomPacketPayload {
  public static final Type<PowerPayload> TYPE = new Type<>(
    FallenCrowns.id("power")
  );

  public static final StreamCodec<FriendlyByteBuf, PowerPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      PowerPayload::slot,
      ByteBufCodecs.VAR_INT,
      PowerPayload::power,
      PowerPayload::new
    );

  /** For the power field when the slot should just be used. */
  public static final int USE = 1000;

  @Override
  public Type<PowerPayload> type() {
    return TYPE;
  }
}
