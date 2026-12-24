package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: all your mounts, opens the stable. */
public record StablePayload(List<Entry> mounts) implements CustomPacketPayload {
  public static final int NEAR = 0;
  public static final int AWAY = 1;
  public static final int HOME = 2;

  public static final Type<StablePayload> TYPE = new Type<>(
    FallenCrowns.id("stable")
  );

  public static final StreamCodec<
    RegistryFriendlyByteBuf,
    StablePayload
  > CODEC = Entry.CODEC.apply(ByteBufCodecs.list()).map(
    StablePayload::new,
    StablePayload::mounts
  );

  /** What the list shows of one mount. Only dragons have a breed. */
  public record Entry(
    UUID id,
    Component name,
    String kind,
    int breed,
    int grown,
    int bond,
    float bondProgress,
    float health,
    float maxHealth,
    boolean saddled,
    int place,
    int recovers
  ) {
    static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC =
      StreamCodec.ofMember(Entry::write, Entry::new);

    private Entry(RegistryFriendlyByteBuf buffer) {
      this(
        buffer.readUUID(),
        ComponentSerialization.STREAM_CODEC.decode(buffer),
        buffer.readUtf(),
        buffer.readVarInt() - 1,
        buffer.readVarInt(),
        buffer.readVarInt(),
        buffer.readFloat(),
        buffer.readFloat(),
        buffer.readFloat(),
        buffer.readBoolean(),
        buffer.readVarInt(),
        buffer.readVarInt()
      );
    }

    private void write(RegistryFriendlyByteBuf buffer) {
      buffer.writeUUID(id);
      ComponentSerialization.STREAM_CODEC.encode(buffer, name);
      buffer.writeUtf(kind);
      buffer.writeVarInt(breed + 1);
      buffer.writeVarInt(grown);
      buffer.writeVarInt(bond);
      buffer.writeFloat(bondProgress);
      buffer.writeFloat(health);
      buffer.writeFloat(maxHealth);
      buffer.writeBoolean(saddled);
      buffer.writeVarInt(place);
      buffer.writeVarInt(recovers);
    }
  }

  @Override
  public Type<StablePayload> type() {
    return TYPE;
  }
}
