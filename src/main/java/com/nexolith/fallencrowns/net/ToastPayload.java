package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a popup in the corner. */
public record ToastPayload(
  String kind,
  String text
) implements CustomPacketPayload {
  public static final Type<ToastPayload> TYPE = new Type<>(
    FallenCrowns.id("toast")
  );

  public static final StreamCodec<FriendlyByteBuf, ToastPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8,
      ToastPayload::kind,
      ByteBufCodecs.STRING_UTF8,
      ToastPayload::text,
      ToastPayload::new
    );

  @Override
  public Type<ToastPayload> type() {
    return TYPE;
  }
}
