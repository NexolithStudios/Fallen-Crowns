package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: show me the way for this tale, or for none. */
public record TrackPayload(
  Optional<ResourceLocation> tale
) implements CustomPacketPayload {
  public static final Type<TrackPayload> TYPE = new Type<>(
    FallenCrowns.id("track")
  );

  public static final StreamCodec<FriendlyByteBuf, TrackPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
      TrackPayload::tale,
      TrackPayload::new
    );

  @Override
  public Type<TrackPayload> type() {
    return TYPE;
  }
}
