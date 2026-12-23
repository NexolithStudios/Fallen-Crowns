package com.nexolith.fallencrowns.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A stone that a player has touched and can travel to. */
public record Waystone(
  ResourceKey<Level> dimension,
  BlockPos pos,
  Component name
) {
  static final Codec<List<Waystone>> LIST_CODEC =
    RecordCodecBuilder.<Waystone>create(stone ->
      stone
        .group(
          ResourceKey.codec(Registries.DIMENSION)
            .fieldOf("dimension")
            .forGetter(Waystone::dimension),
          BlockPos.CODEC.fieldOf("pos").forGetter(Waystone::pos),
          ComponentSerialization.CODEC.fieldOf("name").forGetter(Waystone::name)
        )
        .apply(stone, Waystone::new)
    ).listOf();

  static final StreamCodec<
    RegistryFriendlyByteBuf,
    List<Waystone>
  > LIST_STREAM = StreamCodec.composite(
    ResourceKey.streamCodec(Registries.DIMENSION),
    Waystone::dimension,
    BlockPos.STREAM_CODEC,
    Waystone::pos,
    ComponentSerialization.STREAM_CODEC,
    Waystone::name,
    Waystone::new
  ).apply(ByteBufCodecs.list());

  public boolean isAt(ResourceKey<Level> dimension, BlockPos pos) {
    return this.dimension == dimension && this.pos.equals(pos);
  }
}
