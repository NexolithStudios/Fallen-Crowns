package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Client to server: what a rider just did with his mount. */
public record RidingPayload(Signal signal) implements CustomPacketPayload {
  public enum Signal {
    ATTACK,
    STOP_ATTACK,
    TAKE_OFF,
    LAND,
    JUMP,
  }

  public static final Type<RidingPayload> TYPE = new Type<>(
    FallenCrowns.id("riding")
  );

  public static final StreamCodec<FriendlyByteBuf, RidingPayload> CODEC =
    StreamCodec.composite(
      NeoForgeStreamCodecs.enumCodec(Signal.class),
      RidingPayload::signal,
      RidingPayload::new
    );

  @Override
  public Type<RidingPayload> type() {
    return TYPE;
  }
}
