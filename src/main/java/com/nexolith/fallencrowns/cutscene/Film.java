package com.nexolith.fallencrowns.cutscene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.phys.Vec3;

/**
 * One cutscene, read from data/fallencrowns/cutscene. All times are seconds
 * since it started, all spots count from its {@link Stage}.
 */
public record Film(
  double length,
  double mark,
  Optional<Walk> walk,
  List<Shot> shots,
  List<Cue> cues
) {
  public static final Codec<Film> CODEC = RecordCodecBuilder.create(i ->
    i
      .group(
        Codec.DOUBLE.fieldOf("length").forGetter(Film::length),
        Codec.DOUBLE.optionalFieldOf("mark", 0.0).forGetter(Film::mark),
        Walk.CODEC.optionalFieldOf("walk").forGetter(Film::walk),
        Shot.CODEC.listOf().fieldOf("shots").forGetter(Film::shots),
        Cue.CODEC.listOf()
          .optionalFieldOf("cues", List.of())
          .forGetter(Film::cues)
      )
      .apply(i, Film::new)
  );

  /**
   * The players walk in. After that they stand at the film's mark, that many
   * blocks in front of the boss.
   */
  public record Walk(double from, double to, double start, double end) {
    static final Codec<Walk> CODEC = RecordCodecBuilder.create(i ->
      i
        .group(
          Codec.DOUBLE.fieldOf("from").forGetter(Walk::from),
          Codec.DOUBLE.fieldOf("to").forGetter(Walk::to),
          Codec.DOUBLE.fieldOf("start").forGetter(Walk::start),
          Codec.DOUBLE.fieldOf("end").forGetter(Walk::end)
        )
        .apply(i, Walk::new)
    );
  }

  /**
   * The camera moves through all its views. A soft shot starts and ends
   * slowly, and a shot with home ends in the player's own eyes.
   */
  public record Shot(
    double from,
    double to,
    boolean soft,
    boolean home,
    List<View> views
  ) {
    static final Codec<Shot> CODEC = RecordCodecBuilder.create(i ->
      i
        .group(
          Codec.DOUBLE.fieldOf("from").forGetter(Shot::from),
          Codec.DOUBLE.fieldOf("to").forGetter(Shot::to),
          Codec.BOOL.optionalFieldOf("soft", false).forGetter(Shot::soft),
          Codec.BOOL.optionalFieldOf("home", false).forGetter(Shot::home),
          View.CODEC.listOf(1, 64).fieldOf("views").forGetter(Shot::views)
        )
        .apply(i, Shot::new)
    );
  }

  /** Where the camera is and what it looks at. */
  public record View(Vec3 eye, Vec3 look, double fov, double roll) {
    static final Codec<View> CODEC = RecordCodecBuilder.create(i ->
      i
        .group(
          Vec3.CODEC.fieldOf("eye").forGetter(View::eye),
          Vec3.CODEC.fieldOf("look").forGetter(View::look),
          Codec.DOUBLE.optionalFieldOf("fov", 60.0).forGetter(View::fov),
          Codec.DOUBLE.optionalFieldOf("roll", 0.0).forGetter(View::roll)
        )
        .apply(i, View::new)
    );
  }

  /**
   * Something that happens during the film. What the other fields mean depends
   * on the action, see CutsceneCues for most of them.
   */
  public record Cue(
    double at,
    double until,
    String action,
    String id,
    Vec3 pos,
    Vec3 to,
    Vec3 spread,
    double count,
    float size,
    float pitch,
    float speed
  ) {
    static final Codec<Cue> CODEC = RecordCodecBuilder.create(i ->
      i
        .group(
          Codec.DOUBLE.fieldOf("at").forGetter(Cue::at),
          Codec.DOUBLE.optionalFieldOf("until", 0.0).forGetter(Cue::until),
          Codec.STRING.fieldOf("do").forGetter(Cue::action),
          Codec.STRING.optionalFieldOf("id", "").forGetter(Cue::id),
          Vec3.CODEC.optionalFieldOf("pos", Vec3.ZERO).forGetter(Cue::pos),
          Vec3.CODEC.optionalFieldOf("to", Vec3.ZERO).forGetter(Cue::to),
          Vec3.CODEC.optionalFieldOf("spread", Vec3.ZERO).forGetter(
            Cue::spread
          ),
          Codec.DOUBLE.optionalFieldOf("count", 1.0).forGetter(Cue::count),
          Codec.FLOAT.optionalFieldOf("size", 1F).forGetter(Cue::size),
          Codec.FLOAT.optionalFieldOf("pitch", 1F).forGetter(Cue::pitch),
          Codec.FLOAT.optionalFieldOf("speed", 0F).forGetter(Cue::speed)
        )
        .apply(i, Cue::new)
    );

    /** Boss moves and the weather belong to the server, the rest is a show. */
    boolean isForServer() {
      return action.equals("boss") || action.equals("weather");
    }

    /** True in the one tick in which it starts. The first tick is 1. */
    public boolean startsAt(int tick) {
      return tick == Math.max(1, Math.round(at * 20));
    }

    public boolean runsAt(int tick) {
      return tick >= Math.round(at * 20) && tick <= Math.round(until * 20);
    }
  }
}
