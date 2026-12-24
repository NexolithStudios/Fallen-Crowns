package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Somebody kneels down at the water and drinks from their hands. */
public record SipPayload() implements CustomPacketPayload {
  public static final Type<SipPayload> TYPE = new Type<>(
    FallenCrowns.id("sip")
  );

  public static final StreamCodec<ByteBuf, SipPayload> CODEC = StreamCodec.unit(
    new SipPayload()
  );

  @Override
  public Type<SipPayload> type() {
    return TYPE;
  }
}
