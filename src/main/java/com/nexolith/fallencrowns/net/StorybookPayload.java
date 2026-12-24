package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: open this picture book. */
public record StorybookPayload(String book) implements CustomPacketPayload {
  public static final Type<StorybookPayload> TYPE = new Type<>(
    FallenCrowns.id("storybook")
  );

  public static final StreamCodec<FriendlyByteBuf, StorybookPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8,
      StorybookPayload::book,
      StorybookPayload::new
    );

  @Override
  public Type<StorybookPayload> type() {
    return TYPE;
  }
}
