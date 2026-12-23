package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: open the map of waystones. You stand at this one. */
public record WaystonesPayload(BlockPos here) implements CustomPacketPayload {
  public static final Type<WaystonesPayload> TYPE = new Type<>(
    FallenCrowns.id("waystones")
  );

  public static final StreamCodec<FriendlyByteBuf, WaystonesPayload> CODEC =
    StreamCodec.composite(
      BlockPos.STREAM_CODEC,
      WaystonesPayload::here,
      WaystonesPayload::new
    );

  @Override
  public Type<WaystonesPayload> type() {
    return TYPE;
  }
}
