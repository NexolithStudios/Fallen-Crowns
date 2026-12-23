package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: open the talk screen. */
public record DialoguePayload(
  int entityId,
  String role,
  int quest,
  int state
) implements CustomPacketPayload {
  public static final Type<DialoguePayload> TYPE = new Type<>(
    FallenCrowns.id("dialogue")
  );

  public static final StreamCodec<FriendlyByteBuf, DialoguePayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      DialoguePayload::entityId,
      ByteBufCodecs.STRING_UTF8,
      DialoguePayload::role,
      ByteBufCodecs.VAR_INT,
      DialoguePayload::quest,
      ByteBufCodecs.VAR_INT,
      DialoguePayload::state,
      DialoguePayload::new
    );

  @Override
  public Type<DialoguePayload> type() {
    return TYPE;
  }
}
