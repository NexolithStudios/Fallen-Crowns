package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.sound.Surroundings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Server to client: you walked into a town, a castle, or out again. */
public record SurroundingsPayload(
  Surroundings surroundings
) implements CustomPacketPayload {
  public static final Type<SurroundingsPayload> TYPE = new Type<>(
    FallenCrowns.id("surroundings")
  );

  public static final StreamCodec<FriendlyByteBuf, SurroundingsPayload> CODEC =
    StreamCodec.composite(
      NeoForgeStreamCodecs.enumCodec(Surroundings.class),
      SurroundingsPayload::surroundings,
      SurroundingsPayload::new
    );

  @Override
  public Type<SurroundingsPayload> type() {
    return TYPE;
  }
}
