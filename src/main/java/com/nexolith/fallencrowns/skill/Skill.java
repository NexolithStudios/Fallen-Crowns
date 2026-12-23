package com.nexolith.fallencrowns.skill;

import com.nexolith.fallencrowns.power.Power;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * Every skill: how often it can be learned, what one rank gives, where its star
 * is on the screen and which skills lead to it. One of those is enough.
 */
public enum Skill {
  // @formatter:off
  SHARP_EDGE(Path.BLADE, 3, 5, 22, 78),
  HEAVY_HAND(Path.BLADE, 3, 10, 60, 78, SHARP_EDGE),
  BLOODLUST(Path.BLADE, 3, 1, 104, 34, HEAVY_HAND),
  BATTLE_RHYTHM(Path.BLADE, 3, 2, 104, 122, HEAVY_HAND),
  FOLLOW_THROUGH(Path.BLADE, 3, 8, 104, 78, HEAVY_HAND, BLOODLUST, BATTLE_RHYTHM),
  BREAKER(Path.BLADE, 2, 15, 150, 58, FOLLOW_THROUGH),
  EXECUTIONER(Path.BLADE, 2, 12, 150, 98, FOLLOW_THROUGH),
  LAST_STAND(Path.BLADE, 1, 25, 194, 78, BREAKER, EXECUTIONER),
  WHIRLWIND(Path.BLADE, Power.WHIRLWIND, 238, 78, LAST_STAND),

  VIGOR(Path.GUARDIAN, 3, 2, 131, 138),
  IRON_SKIN(Path.GUARDIAN, 3, 3, 92, 112, VIGOR),
  STEADFAST(Path.GUARDIAN, 2, 20, 170, 112, VIGOR),
  SHIELD_MASTER(Path.GUARDIAN, 3, 2, 84, 68, IRON_SKIN),
  RENEWAL(Path.GUARDIAN, 3, 8, 178, 68, STEADFAST),
  QUICK_GUARD(Path.GUARDIAN, 2, 25, 92, 24, SHIELD_MASTER),
  UNBROKEN(Path.GUARDIAN, 1, 1, 170, 24, RENEWAL),
  RIPOSTE(Path.GUARDIAN, 2, 40, 131, 18, QUICK_GUARD, UNBROKEN),
  BULWARK(Path.GUARDIAN, Power.BULWARK, 131, 74, RIPOSTE),

  STEADY_AIM(Path.RANGER, 3, 6, 22, 78),
  LIGHT_FEET(Path.RANGER, 3, 3, 72, 78, STEADY_AIM),
  FLETCHER(Path.RANGER, 3, 12, 94, 22, LIGHT_FEET),
  QUICK_DRAW(Path.RANGER, 2, 15, 94, 134, LIGHT_FEET),
  LONG_SHOT(Path.RANGER, 2, 12, 142, 36, FLETCHER),
  TWIN_SHOT(Path.RANGER, 2, 15, 142, 120, QUICK_DRAW),
  HEADHUNTER(Path.RANGER, 2, 15, 164, 78, LIGHT_FEET, LONG_SHOT, TWIN_SHOT),
  MARKED_PREY(Path.RANGER, 2, 6, 202, 78, HEADHUNTER),
  ARROW_RAIN(Path.RANGER, Power.ARROW_RAIN, 240, 78, MARKED_PREY),

  NIMBLE(Path.SHADOW, 3, 3, 168, 138),
  KEEN_EYE(Path.SHADOW, 3, 4, 112, 134, NIMBLE),
  BACKSTAB(Path.SHADOW, 3, 12, 78, 104, KEEN_EYE),
  SOFT_STEPS(Path.SHADOW, 2, 20, 78, 54, BACKSTAB),
  SLIP_AWAY(Path.SHADOW, 2, 2, 112, 24, SOFT_STEPS),
  DAGGER_DANCE(Path.SHADOW, 3, 8, 128, 98, NIMBLE),
  DEEP_CUTS(Path.SHADOW, 2, 3, 128, 58, DAGGER_DANCE),
  COUNTER(Path.SHADOW, 1, 20, 168, 18, SLIP_AWAY, DEEP_CUTS),
  SHADOWSTEP(Path.SHADOW, Power.SHADOWSTEP, 208, 78, COUNTER),

  SPELL_POWER(Path.ARCANE, 3, 6, 131, 140),
  QUICK_MIND(Path.ARCANE, 3, 6, 87, 122, SPELL_POWER),
  TWIN_BOLT(Path.ARCANE, 2, 15, 175, 122, SPELL_POWER),
  CROWN_BOND(Path.ARCANE, 3, 6, 69, 78, QUICK_MIND),
  SIPHON(Path.ARCANE, 2, 2, 193, 78, TWIN_BOLT),
  WARDING(Path.ARCANE, 2, 10, 87, 34, CROWN_BOND),
  LINGERING(Path.ARCANE, 2, 25, 175, 34, SIPHON),
  WIDE_MAGIC(Path.ARCANE, 1, 20, 131, 16, WARDING, LINGERING),
  OVERLOAD(Path.ARCANE, Power.OVERLOAD, 131, 78, WIDE_MAGIC),

  ENDURANCE(Path.WILD, 3, 10, 131, 140),
  HEARTY_EATER(Path.WILD, 3, 1, 131, 102, ENDURANCE),
  MINER(Path.WILD, 3, 10, 88, 86, HEARTY_EATER),
  FEATHER_FEET(Path.WILD, 2, 20, 174, 86, HEARTY_EATER),
  PROSPECTOR(Path.WILD, 3, 8, 46, 60, MINER),
  REGROWTH(Path.WILD, 2, 1, 216, 60, FEATHER_FEET),
  SCAVENGER(Path.WILD, 2, 15, 84, 34, MINER, PROSPECTOR),
  PACK_LEADER(Path.WILD, 1, 50, 178, 34, FEATHER_FEET, REGROWTH),
  BEAST_CALL(Path.WILD, Power.BEAST_CALL, 131, 18, SCAVENGER, PACK_LEADER);

  // @formatter:on

  /** Points in the path before its art can be learned. */
  public static final int ART_POINTS = 10;

  public final String id = name().toLowerCase(Locale.ROOT);
  public final Path path;
  public final int ranks;
  public final int amount;
  public final int x;
  public final int y;
  public final List<Skill> after;

  /** What an art puts on the power keys, null for everything else. */
  @Nullable
  public final Power art;

  Skill(Path path, int ranks, int amount, int x, int y, Skill... after) {
    this(path, ranks, amount, null, x, y, after);
  }

  Skill(Path path, Power art, int x, int y, Skill... after) {
    this(path, 1, 0, art, x, y, after);
  }

  Skill(
    Path path,
    int ranks,
    int amount,
    @Nullable Power art,
    int x,
    int y,
    Skill... after
  ) {
    this.path = path;
    this.ranks = ranks;
    this.amount = amount;
    this.art = art;
    this.x = x;
    this.y = y;
    this.after = List.of(after);
  }

  public MutableComponent title() {
    return Component.translatable(
      art == null ? "skill.fallencrowns." + id : "power.fallencrowns." + id
    );
  }

  /** What it does at that rank. */
  public MutableComponent description(int rank) {
    return Component.translatable(
      (art == null ? "skill.fallencrowns." : "power.fallencrowns.") +
        id +
        ".desc",
      rank * amount
    );
  }
}
