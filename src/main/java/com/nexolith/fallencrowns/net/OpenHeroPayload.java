package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: show me my gear. */
public record OpenHeroPayload() implements CustomPacketPayload {
  public static final Type<OpenHeroPayload> TYPE = new Type<>(
    FallenCrowns.id("open_hero")
  );

  public static final StreamCodec<ByteBuf, OpenHeroPayload> CODEC =
    StreamCodec.unit(new OpenHeroPayload());

  @Override
  public Type<OpenHeroPayload> type() {
    return TYPE;
  }
}
