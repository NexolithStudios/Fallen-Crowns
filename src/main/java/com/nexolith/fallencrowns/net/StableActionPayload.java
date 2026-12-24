package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Client to server: what should happen with one of your mounts. */
public record StableActionPayload(
  Action action,
  UUID mount
) implements CustomPacketPayload {
  public enum Action {
    OPEN,
    WHISTLE,
    CALL,
    HOME,
    FREE,
  }

  public static final Type<StableActionPayload> TYPE = new Type<>(
    FallenCrowns.id("stable_action")
  );

  public static final StreamCodec<FriendlyByteBuf, StableActionPayload> CODEC =
    StreamCodec.composite(
      NeoForgeStreamCodecs.enumCodec(Action.class),
      StableActionPayload::action,
      UUIDUtil.STREAM_CODEC,
      StableActionPayload::mount,
      StableActionPayload::new
    );

  /** For the actions that don't need to say which one. */
  public StableActionPayload(Action action) {
    this(action, Util.NIL_UUID);
  }

  @Override
  public Type<StableActionPayload> type() {
    return TYPE;
  }
}
