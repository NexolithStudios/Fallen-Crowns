package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.cutscene.Film;
import com.nexolith.fallencrowns.cutscene.Stage;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a cutscene starts. The cast are the players in it. */
public record CutscenePayload(
  Film film,
  int bossId,
  Stage stage,
  boolean victory,
  List<Integer> cast
) implements CustomPacketPayload {
  public static final Type<CutscenePayload> TYPE = new Type<>(
    FallenCrowns.id("cutscene")
  );

  public static final StreamCodec<ByteBuf, CutscenePayload> CODEC =
    StreamCodec.composite(
      ByteBufCodecs.fromCodec(Film.CODEC),
      CutscenePayload::film,
      ByteBufCodecs.VAR_INT,
      CutscenePayload::bossId,
      Stage.STREAM_CODEC,
      CutscenePayload::stage,
      ByteBufCodecs.BOOL,
      CutscenePayload::victory,
      ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
      CutscenePayload::cast,
      CutscenePayload::new
    );

  @Override
  public Type<CutscenePayload> type() {
    return TYPE;
  }
}
