package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: what the player picked in the talk screen. */
public record DialogueChoicePayload(
  int entityId,
  int choice
) implements CustomPacketPayload {
  public static final Type<DialogueChoicePayload> TYPE = new Type<>(
    FallenCrowns.id("dialogue_choice")
  );

  public static final StreamCodec<
    FriendlyByteBuf,
    DialogueChoicePayload
  > CODEC = StreamCodec.composite(
    ByteBufCodecs.VAR_INT,
    DialogueChoicePayload::entityId,
    ByteBufCodecs.VAR_INT,
    DialogueChoicePayload::choice,
    DialogueChoicePayload::new
  );

  @Override
  public Type<DialogueChoicePayload> type() {
    return TYPE;
  }
}
