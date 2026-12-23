package com.nexolith.fallencrowns.entity;

import java.util.List;
import java.util.function.Consumer;

/** One attack: its animation, when to use it and what happens on which tick. */
public record Attack(
  String animation,
  int length,
  double minRange,
  double maxRange,
  int weight,
  int cooldown,
  boolean enragedOnly,
  List<Step> steps
) {
  /** The creature stops turning a moment before the first step lands. */
  int commitTick() {
    return steps.isEmpty() ? length : Math.max(1, steps.getFirst().from() - 5);
  }

  public record Step(int from, int to, int every, Consumer<RealmMob> action) {
    boolean runsAt(int tick) {
      return tick >= from && tick <= to && (tick - from) % every == 0;
    }
  }
}
