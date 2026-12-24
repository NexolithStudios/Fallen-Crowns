package com.nexolith.fallencrowns.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * One thing to do in a tale.
 *
 * @param what an item, a creature (or #tag), a realm or a deed
 * @param who the person to talk to
 * @param at the place the arrow points to
 * @param near look for that place close to this other one
 * @param say how many pages the person has to say
 * @param page the lost page you find on the way
 * @param gives what you get right away, not at the end of the tale
 */
public record Step(
  Goal goal,
  String what,
  int count,
  String who,
  Optional<ResourceLocation> at,
  Optional<ResourceLocation> near,
  int say,
  String page,
  List<ItemStack> gives
) {
  static final Codec<Step> CODEC = RecordCodecBuilder.create(instance ->
    instance
      .group(
        Goal.CODEC.fieldOf("goal").forGetter(Step::goal),
        Codec.STRING.optionalFieldOf("what", "").forGetter(Step::what),
        Codec.intRange(1, 10000)
          .optionalFieldOf("count", 1)
          .forGetter(Step::count),
        Codec.STRING.optionalFieldOf("who", "").forGetter(Step::who),
        ResourceLocation.CODEC.optionalFieldOf("at").forGetter(Step::at),
        ResourceLocation.CODEC.optionalFieldOf("near").forGetter(Step::near),
        Codec.INT.optionalFieldOf("say", 0).forGetter(Step::say),
        Codec.STRING.optionalFieldOf("page", "").forGetter(Step::page),
        ItemStack.CODEC.listOf()
          .optionalFieldOf("gives", List.of())
          .forGetter(Step::gives)
      )
      .apply(instance, Step::new)
  );

  /** It only ends in a conversation. */
  public boolean isSpeech() {
    return goal == Goal.TALK || goal == Goal.BRING;
  }
}
