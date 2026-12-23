package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: you found a new place. The name is a translation key. Lands
 * also say from which level on you should walk around there, others say 0.
 */
public record PlacePayload(
  String name,
  int xp,
  int level
) implements CustomPacketPayload {
  public static final Type<PlacePayload> TYPE = new Type<>(
    FallenCrowns.id("place")
  );

  public static final StreamCodec<FriendlyByteBuf, PlacePayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8,
      PlacePayload::name,
      ByteBufCodecs.VAR_INT,
      PlacePayload::xp,
      ByteBufCodecs.VAR_INT,
      PlacePayload::level,
      PlacePayload::new
    );

  @Override
  public Type<PlacePayload> type() {
    return TYPE;
  }
}
