package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: something new in the journal. It's the number of the step
 * that is over, or one of the words below. For a lost page the tale is the page.
 */
public record TalePayload(
  ResourceLocation tale,
  int news
) implements CustomPacketPayload {
  public static final int BEGUN = -1;
  public static final int DONE = -2;
  public static final int PAGE = -3;

  public static final Type<TalePayload> TYPE = new Type<>(
    FallenCrowns.id("tale")
  );

  public static final StreamCodec<FriendlyByteBuf, TalePayload> CODEC =
    StreamCodec.composite(
      ResourceLocation.STREAM_CODEC,
      TalePayload::tale,
      ByteBufCodecs.INT,
      TalePayload::news,
      TalePayload::new
    );

  @Override
  public Type<TalePayload> type() {
    return TYPE;
  }
}
