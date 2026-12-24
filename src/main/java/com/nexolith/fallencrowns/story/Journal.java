package com.nexolith.fallencrowns.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/**
 * What a hero has written down.
 *
 * @param active the tales they are in the middle of
 * @param done the ones that are over
 * @param places every kind of place they have been to
 * @param pages the lost pages they found
 * @param tracked the tale that the arrow is for
 */
public record Journal(
  Map<ResourceLocation, Progress> active,
  List<ResourceLocation> done,
  List<ResourceLocation> places,
  List<String> pages,
  Optional<ResourceLocation> tracked
) {
  public record Progress(int step, int count) {
    static final Codec<Progress> CODEC = RecordCodecBuilder.create(instance ->
      instance
        .group(
          Codec.INT.fieldOf("step").forGetter(Progress::step),
          Codec.INT.fieldOf("count").forGetter(Progress::count)
        )
        .apply(instance, Progress::new)
    );
  }

  static final Journal EMPTY = new Journal(
    Map.of(),
    List.of(),
    List.of(),
    List.of(),
    Optional.empty()
  );

  static final Codec<Journal> CODEC = RecordCodecBuilder.create(instance ->
    instance
      .group(
        Codec.unboundedMap(ResourceLocation.CODEC, Progress.CODEC)
          .fieldOf("active")
          .forGetter(Journal::active),
        ResourceLocation.CODEC.listOf()
          .fieldOf("done")
          .forGetter(Journal::done),
        ResourceLocation.CODEC.listOf()
          .fieldOf("places")
          .forGetter(Journal::places),
        Codec.STRING.listOf().fieldOf("pages").forGetter(Journal::pages),
        ResourceLocation.CODEC.optionalFieldOf("tracked").forGetter(
          Journal::tracked
        )
      )
      .apply(instance, Journal::new)
  );

  Journal with(ResourceLocation tale, int step, int count) {
    Map<ResourceLocation, Progress> all = new HashMap<>(active);
    all.put(tale, new Progress(step, count));
    return new Journal(Map.copyOf(all), done, places, pages, tracked);
  }

  Journal without(ResourceLocation tale) {
    Map<ResourceLocation, Progress> all = new HashMap<>(active);
    all.remove(tale);
    return new Journal(
      Map.copyOf(all),
      done,
      places,
      pages,
      tracked.filter(other -> !other.equals(tale))
    );
  }

  Journal finish(ResourceLocation tale) {
    Journal rest = without(tale);
    return new Journal(
      rest.active,
      add(done, tale),
      places,
      pages,
      rest.tracked
    );
  }

  Journal visit(ResourceLocation place) {
    return new Journal(active, done, add(places, place), pages, tracked);
  }

  Journal find(String page) {
    return new Journal(active, done, places, add(pages, page), tracked);
  }

  Journal track(Optional<ResourceLocation> tale) {
    return new Journal(active, done, places, pages, tale);
  }

  private static <T> List<T> add(List<T> list, T more) {
    if (list.contains(more)) return list;
    List<T> all = new ArrayList<>(list);
    all.add(more);
    return List.copyOf(all);
  }
}
