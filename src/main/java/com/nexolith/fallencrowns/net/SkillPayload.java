package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: learn a skill, or take all of them back. */
public record SkillPayload(int skill) implements CustomPacketPayload {
  public static final Type<SkillPayload> TYPE = new Type<>(
    FallenCrowns.id("skill")
  );

  public static final StreamCodec<FriendlyByteBuf, SkillPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.VAR_INT,
      SkillPayload::skill,
      SkillPayload::new
    );

  public static final int RESET = -1;

  @Override
  public Type<SkillPayload> type() {
    return TYPE;
  }
}
