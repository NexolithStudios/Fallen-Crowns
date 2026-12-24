package com.nexolith.fallencrowns.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.fallencrowns.FallenCrowns;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A chapter of the story, or a side quest. They come from data packs:
 * data/[pack]/fallencrowns/tale/[name].json, and their words are in the
 * language file under tale.[pack].[name].
 *
 * @param chapter its number in the story, or 0 for a side quest
 * @param after the tale that has to be over first
 * @param level the hero's level a side quest waits for
 * @param giver who tells you about a side quest
 * @param offer how many pages that takes
 * @param opening a picture book to show at the start
 * @param closing the same for the end
 */
public record Tale(
  int chapter,
  Optional<ResourceLocation> after,
  int level,
  String giver,
  int offer,
  Optional<String> opening,
  Optional<String> closing,
  List<Step> steps,
  List<ItemStack> rewards,
  int xp
) {
  public static final ResourceKey<Registry<Tale>> REGISTRY =
    ResourceKey.createRegistryKey(FallenCrowns.id("tale"));

  public static final Codec<Tale> CODEC = RecordCodecBuilder.create(instance ->
    instance
      .group(
        Codec.INT.optionalFieldOf("chapter", 0).forGetter(Tale::chapter),
        ResourceLocation.CODEC.optionalFieldOf("after").forGetter(Tale::after),
        Codec.INT.optionalFieldOf("level", 0).forGetter(Tale::level),
        Codec.STRING.optionalFieldOf("giver", "").forGetter(Tale::giver),
        Codec.INT.optionalFieldOf("offer", 0).forGetter(Tale::offer),
        Codec.STRING.optionalFieldOf("opening").forGetter(Tale::opening),
        Codec.STRING.optionalFieldOf("closing").forGetter(Tale::closing),
        Step.CODEC.listOf(1, 32).fieldOf("steps").forGetter(Tale::steps),
        ItemStack.CODEC.listOf()
          .optionalFieldOf("rewards", List.of())
          .forGetter(Tale::rewards),
        Codec.INT.optionalFieldOf("xp", 0).forGetter(Tale::xp)
      )
      .apply(instance, Tale::new)
  );

  public boolean isStory() {
    return chapter > 0;
  }

  // ---- its words ----

  /** The key of its title. Everything else starts with this. */
  public static String key(ResourceLocation tale) {
    return tale.toLanguageKey("tale");
  }

  public static Component title(ResourceLocation tale) {
    return Component.translatable(key(tale));
  }

  /** What to do, for the journal and the corner of the screen. */
  public static Component goal(ResourceLocation tale, int step) {
    return Component.translatable(key(tale) + "." + (step + 1));
  }

  /** What the hero writes down once it is done. */
  public static Component log(ResourceLocation tale, int step) {
    return Component.translatable(key(tale) + "." + (step + 1) + ".log");
  }
}
