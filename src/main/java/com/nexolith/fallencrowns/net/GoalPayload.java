package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: where the arrow in the corner points to. */
public record GoalPayload(
  Optional<GlobalPos> spot,
  boolean searching
) implements CustomPacketPayload {
  public static final GoalPayload NONE = new GoalPayload(
    Optional.empty(),
    false
  );
  public static final GoalPayload SEARCHING = new GoalPayload(
    Optional.empty(),
    true
  );

  public static final Type<GoalPayload> TYPE = new Type<>(
    FallenCrowns.id("goal")
  );

  public static final StreamCodec<FriendlyByteBuf, GoalPayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.optional(GlobalPos.STREAM_CODEC),
      GoalPayload::spot,
      ByteBufCodecs.BOOL,
      GoalPayload::searching,
      GoalPayload::new
    );

  @Override
  public Type<GoalPayload> type() {
    return TYPE;
  }
}
