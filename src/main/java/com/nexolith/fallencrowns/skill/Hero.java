package com.nexolith.fallencrowns.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A player's level, experience, skills and the places they have found. */
public record Hero(
  int level,
  int xp,
  Map<Skill, Integer> ranks,
  List<Long> places
) {
  public static final int MAX_LEVEL = 50;

  static final Hero NEW = new Hero(1, 0, Map.of(), List.of());

  // By name, so that skills can be added and moved without losing any.
  private static final Codec<Map<Skill, Integer>> RANKS = Codec.unboundedMap(
    Codec.STRING,
    Codec.INT
  ).xmap(Hero::fromNames, Hero::toNames);

  static final Codec<Hero> CODEC = RecordCodecBuilder.create(instance ->
    instance
      .group(
        Codec.INT.fieldOf("level").forGetter(Hero::level),
        Codec.INT.fieldOf("xp").forGetter(Hero::xp),
        RANKS.fieldOf("skills").forGetter(Hero::ranks),
        Codec.LONG.listOf().fieldOf("places").forGetter(Hero::places)
      )
      .apply(instance, Hero::new)
  );

  /** The places stay on the server. */
  static final StreamCodec<ByteBuf, Hero> STREAM_CODEC = StreamCodec.composite(
    ByteBufCodecs.VAR_INT,
    Hero::level,
    ByteBufCodecs.VAR_INT,
    Hero::xp,
    ByteBufCodecs.map(
      HashMap::new,
      ByteBufCodecs.VAR_INT.map(i -> Skill.values()[i], Skill::ordinal),
      ByteBufCodecs.VAR_INT
    ),
    Hero::ranks,
    (level, xp, ranks) -> new Hero(level, xp, ranks, List.of())
  );

  /** Experience from this level to the next one. */
  public static int needed(int level) {
    return 40 + level * 12 + (level * level) / 2;
  }

  public int rank(Skill skill) {
    return ranks.getOrDefault(skill, 0);
  }

  /** Points spent in one path. */
  public int spent(Path path) {
    return ranks
      .entrySet()
      .stream()
      .filter(entry -> entry.getKey().path == path)
      .mapToInt(Map.Entry::getValue)
      .sum();
  }

  /** Points that are still there to spend. One comes with every level. */
  public int points() {
    return level - ranks.values().stream().mapToInt(Integer::intValue).sum();
  }

  /** One skill before it is known, and enough points in the path for an art. */
  public boolean isOpen(Skill skill) {
    return (
      (skill.after.isEmpty() ||
        skill.after.stream().anyMatch(before -> rank(before) > 0)) &&
      (skill.art == null || spent(skill.path) >= Skill.ART_POINTS)
    );
  }

  public boolean canLearn(Skill skill) {
    return points() > 0 && rank(skill) < skill.ranks && isOpen(skill);
  }

  Hero learn(Skill skill) {
    Map<Skill, Integer> more = new EnumMap<>(Skill.class);
    more.putAll(ranks);
    more.merge(skill, 1, Integer::sum);
    return new Hero(level, xp, more, places);
  }

  Hero forgetAll() {
    return new Hero(level, xp, Map.of(), places);
  }

  Hero at(int level, int xp) {
    return new Hero(level, xp, ranks, places);
  }

  /** Goes up as many levels as the experience is enough for. */
  Hero gain(int amount) {
    int reached = level;
    int left = xp + amount;
    while (reached < MAX_LEVEL && left >= needed(reached)) {
      left -= needed(reached++);
    }
    return at(reached, reached == MAX_LEVEL ? 0 : left);
  }

  private static Map<Skill, Integer> fromNames(Map<String, Integer> names) {
    Map<Skill, Integer> ranks = new EnumMap<>(Skill.class);
    for (Skill skill : Skill.values()) {
      int rank = names.getOrDefault(skill.id, 0);
      if (rank > 0) ranks.put(skill, Math.min(rank, skill.ranks));
    }
    return ranks;
  }

  private static Map<String, Integer> toNames(Map<Skill, Integer> ranks) {
    Map<String, Integer> names = new HashMap<>();
    ranks.forEach((skill, rank) -> names.put(skill.id, rank));
    return names;
  }
}
