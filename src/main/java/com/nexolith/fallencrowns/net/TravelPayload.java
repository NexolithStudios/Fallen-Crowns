package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Client to server: take me from this waystone to that one. */
public record TravelPayload(
  BlockPos from,
  ResourceKey<Level> dimension,
  BlockPos pos
) implements CustomPacketPayload {
  public static final Type<TravelPayload> TYPE = new Type<>(
    FallenCrowns.id("travel")
  );

  public static final StreamCodec<FriendlyByteBuf, TravelPayload> CODEC =
    StreamCodec.composite(
      BlockPos.STREAM_CODEC,
      TravelPayload::from,
      ResourceKey.streamCodec(Registries.DIMENSION),
      TravelPayload::dimension,
      BlockPos.STREAM_CODEC,
      TravelPayload::pos,
      TravelPayload::new
    );

  @Override
  public Type<TravelPayload> type() {
    return TYPE;
  }
}
