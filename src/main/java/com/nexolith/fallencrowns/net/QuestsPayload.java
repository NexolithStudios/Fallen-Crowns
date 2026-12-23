package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: every active quest and how far along it is. */
public record QuestsPayload(
  List<Integer> quests,
  List<Integer> progress
) implements CustomPacketPayload {
  public static final Type<QuestsPayload> TYPE = new Type<>(
    FallenCrowns.id("quests")
  );

  public static final StreamCodec<FriendlyByteBuf, QuestsPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      QuestsPayload::quests,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      QuestsPayload::progress,
      QuestsPayload::new
    );

  @Override
  public Type<QuestsPayload> type() {
    return TYPE;
  }
}
