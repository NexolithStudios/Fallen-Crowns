package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** To the client: the cutscene is over. To the server: I want to skip it. */
public record CutsceneEndPayload() implements CustomPacketPayload {
  public static final Type<CutsceneEndPayload> TYPE = new Type<>(
    FallenCrowns.id("cutscene_end")
  );

  public static final StreamCodec<ByteBuf, CutsceneEndPayload> CODEC =
    StreamCodec.unit(new CutsceneEndPayload());

  @Override
  public Type<CutsceneEndPayload> type() {
    return TYPE;
  }
}
