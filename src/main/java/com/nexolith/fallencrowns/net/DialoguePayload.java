package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: somebody says these lines, and after the last one the hero
 * picks a topic. Without any lines the talk is over.
 */
public record DialoguePayload(
  int entityId,
  List<Line> lines,
  List<Topic> topics
) implements CustomPacketPayload {
  /** The answer is what the hero says to hear the next line. */
  public record Line(Component text, Component answer) {
    static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC =
      StreamCodec.composite(
        ComponentSerialization.STREAM_CODEC,
        Line::text,
        ComponentSerialization.STREAM_CODEC,
        Line::answer,
        Line::new
      );
  }

  /** The choice is what the client sends back. */
  public record Topic(String choice, Component text, String icon) {
    /** The icons are sprites under gui/mark, or nothing. */
    public static final String PLAIN = "";
    public static final String STORY = "story";
    public static final String NEW = "new";
    public static final String DONE = "done";

    static final StreamCodec<RegistryFriendlyByteBuf, Topic> CODEC =
      StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8,
        Topic::choice,
        ComponentSerialization.STREAM_CODEC,
        Topic::text,
        ByteBufCodecs.STRING_UTF8,
        Topic::icon,
        Topic::new
      );
  }

  public static final Type<DialoguePayload> TYPE = new Type<>(
    FallenCrowns.id("dialogue")
  );

  public static final StreamCodec<
    RegistryFriendlyByteBuf,
    DialoguePayload
  > CODEC = StreamCodec.composite(
    ByteBufCodecs.VAR_INT,
    DialoguePayload::entityId,
    Line.CODEC.apply(ByteBufCodecs.list()),
    DialoguePayload::lines,
    Topic.CODEC.apply(ByteBufCodecs.list()),
    DialoguePayload::topics,
    DialoguePayload::new
  );

  @Override
  public Type<DialoguePayload> type() {
    return TYPE;
  }
}
