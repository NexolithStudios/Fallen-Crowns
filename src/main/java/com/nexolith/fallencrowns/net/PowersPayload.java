package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: which powers are claimed, equipped and cooling down. */
public record PowersPayload(
  int claimed,
  List<Integer> slots,
  List<Integer> cooldowns
) implements CustomPacketPayload {
  public static final Type<PowersPayload> TYPE = new Type<>(
    FallenCrowns.id("powers")
  );

  public static final StreamCodec<FriendlyByteBuf, PowersPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      PowersPayload::claimed,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      PowersPayload::slots,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      PowersPayload::cooldowns,
      PowersPayload::new
    );

  @Override
  public Type<PowersPayload> type() {
    return TYPE;
  }
}
