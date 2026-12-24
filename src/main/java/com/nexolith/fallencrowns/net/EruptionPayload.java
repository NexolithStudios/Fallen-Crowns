package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.Eruption;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a slice of the floor is about to burn. */
public record EruptionPayload(
  Eruption eruption
) implements CustomPacketPayload {
  public static final Type<EruptionPayload> TYPE = new Type<>(
    FallenCrowns.id("eruption")
  );

  public static final StreamCodec<FriendlyByteBuf, EruptionPayload> CODEC =
    StreamCodec.of(EruptionPayload::write, EruptionPayload::read);

  private static void write(FriendlyByteBuf buffer, EruptionPayload payload) {
    Eruption eruption = payload.eruption;
    buffer.writeVec3(eruption.center);
    buffer.writeEnum(eruption.realm);
    buffer.writeFloat(eruption.from);
    buffer.writeFloat(eruption.width);
    buffer.writeFloat(eruption.radius);
    buffer.writeVarInt(eruption.warning);
  }

  private static EruptionPayload read(FriendlyByteBuf buffer) {
    return new EruptionPayload(
      new Eruption(
        buffer.readVec3(),
        buffer.readEnum(Realm.class),
        buffer.readFloat(),
        buffer.readFloat(),
        buffer.readFloat(),
        buffer.readVarInt()
      )
    );
  }

  @Override
  public Type<EruptionPayload> type() {
    return TYPE;
  }
}
