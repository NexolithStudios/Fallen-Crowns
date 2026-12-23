package com.nexolith.fallencrowns.cutscene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Where a cutscene plays. Every spot in a film counts from here: x is to the
 * boss's left, y is up and z is in front of the boss.
 */
public record Stage(Vec3 origin, float yaw) {
  public static final Codec<Stage> CODEC = RecordCodecBuilder.create(i ->
    i
      .group(
        Vec3.CODEC.fieldOf("origin").forGetter(Stage::origin),
        Codec.FLOAT.fieldOf("yaw").forGetter(Stage::yaw)
      )
      .apply(i, Stage::new)
  );

  public static final StreamCodec<ByteBuf, Stage> STREAM_CODEC =
    ByteBufCodecs.fromCodec(CODEC);

  public Vec3 at(Vec3 spot) {
    return origin.add(turn(spot));
  }

  public Vec3 at(double x, double y, double z) {
    return at(new Vec3(x, y, z));
  }

  public Vec3 turn(Vec3 direction) {
    return direction.yRot(-yaw * Mth.DEG_TO_RAD);
  }
}
