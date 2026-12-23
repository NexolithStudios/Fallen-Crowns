package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a player starts an animation. */
public record AnimatePayload(
  int playerId,
  String animation,
  int ticks,
  boolean firstPerson
) implements CustomPacketPayload {
  public static final Type<AnimatePayload> TYPE = new Type<>(
    FallenCrowns.id("animate")
  );

  public static final StreamCodec<FriendlyByteBuf, AnimatePayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      AnimatePayload::playerId,
      ByteBufCodecs.STRING_UTF8,
      AnimatePayload::animation,
      ByteBufCodecs.VAR_INT,
      AnimatePayload::ticks,
      ByteBufCodecs.BOOL,
      AnimatePayload::firstPerson,
      AnimatePayload::new
    );

  @Override
  public Type<AnimatePayload> type() {
    return TYPE;
  }
}
