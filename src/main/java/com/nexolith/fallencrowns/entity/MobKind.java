package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.sound.Voice;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/** Everything that makes one creature different from another. */
public final class MobKind {

  public enum Rank {
    MOB,
    MINI_BOSS,
    BOSS,
  }

  public enum Movement {
    WALK,
    FLY,
    SWIM,
  }

  public final String id;
  public final Realm realm;
  public final Rank rank;
  public final Movement movement;
  public final float width;
  public final float height;
  public final double health;
  public final double damage;
  final double speed;
  final double armor;
  final List<Attack> attacks = new ArrayList<>();
  final List<String> extras = new ArrayList<>();
  String idle = "idle";
  String walk = "walk";
  String run = "";
  double walkSpeed = 1;
  double runSpeed = 1;
  String sleep = "";
  String awaken = "";
  int awakenTicks;
  int deathTicks = 20;
  int staggerTicks = 30;
  boolean enrages;
  boolean hides;
  boolean bandit;
  private Voice voice;

  MobKind(
    String id,
    Realm realm,
    Rank rank,
    Movement movement,
    float width,
    float height,
    double health,
    double damage,
    double speed,
    double armor
  ) {
    this.id = id;
    this.realm = realm;
    this.rank = rank;
    this.movement = movement;
    this.width = width;
    this.height = height;
    this.health = health;
    this.damage = damage;
    this.speed = speed;
    this.armor = armor;
    voice = Voice.of(realm);
  }

  /** The First King belongs to no realm, so he is gold. */
  public int color() {
    return id.equals("first_king") ? 0xFFC860 : realm.color;
  }

  public boolean isBoss() {
    return rank == Rank.BOSS;
  }

  /** Casters can't hit you up close, so they stay away from you. */
  boolean keepsAway() {
    return attacks
      .stream()
      .noneMatch(attack -> attack.minRange() == 0 && attack.cooldown() == 0);
  }

  /** How much poise damage it takes to stagger this creature. */
  public float poise() {
    return switch (rank) {
      case MOB -> 10 + realm.tier() * 2;
      case MINI_BOSS -> 60 + realm.tier() * 8;
      case BOSS -> 110 + realm.tier() * 14;
    };
  }

  public int staggerTicks() {
    return staggerTicks;
  }

  public Voice voice() {
    return voice;
  }

  // ---- used by MobKinds to describe each creature ----

  MobKind moves(String walk, double walkSpeed, String run, double runSpeed) {
    this.walk = walk;
    this.walkSpeed = walkSpeed;
    this.run = run;
    this.runSpeed = runSpeed;
    return this;
  }

  MobKind lasts(int deathTicks, int staggerTicks) {
    this.deathTicks = deathTicks;
    this.staggerTicks = staggerTicks;
    return this;
  }

  /** Waits asleep until a player comes close. */
  MobKind sleeps(String sleep, String awaken, int awakenTicks) {
    this.sleep = sleep;
    this.awaken = awaken;
    this.awakenTicks = awakenTicks;
    return this;
  }

  /** Nobody sees it before it wakes up. */
  MobKind hides() {
    hides = true;
    return this;
  }

  /** Gets angry at half health. */
  MobKind enrages() {
    enrages = true;
    return this;
  }

  /** One of the living. They get tougher with every crown you own. */
  MobKind bandit() {
    bandit = true;
    return this;
  }

  /** Doesn't sound like the others of its realm. */
  MobKind sounds(Voice voice) {
    this.voice = voice;
    return this;
  }

  MobKind also(String... animations) {
    extras.addAll(List.of(animations));
    return this;
  }

  MobKind attack(String animation, int length, double min, double max) {
    return attack(animation, length, min, max, 10, 0);
  }

  MobKind attack(
    String animation,
    int length,
    double min,
    double max,
    int weight,
    int cooldown
  ) {
    attacks.add(
      new Attack(
        animation,
        length,
        min,
        max,
        weight,
        cooldown,
        false,
        new ArrayList<>()
      )
    );
    return this;
  }

  /** The last attack only happens once it is angry. */
  MobKind whenEnraged() {
    Attack last = attacks.removeLast();
    attacks.add(
      new Attack(
        last.animation(),
        last.length(),
        last.minRange(),
        last.maxRange(),
        last.weight(),
        last.cooldown(),
        true,
        last.steps()
      )
    );
    return this;
  }

  private MobKind at(int tick, Consumer<RealmMob> action) {
    return during(tick, tick, 1, action);
  }

  private MobKind during(
    int from,
    int to,
    int every,
    Consumer<RealmMob> action
  ) {
    attacks
      .getLast()
      .steps()
      .add(new Attack.Step(from, to, every, action));
    return this;
  }

  MobKind hit(int tick, double range, float arc, float power) {
    return at(tick, mob -> MobActions.hit(mob, range, arc, power));
  }

  MobKind slam(int tick, double radius, float power) {
    return at(tick, mob -> MobActions.slam(mob, radius, power));
  }

  /** Jumps so that it lands on the target at the second tick. */
  MobKind leap(int tick, int landing) {
    return at(tick, mob -> MobActions.leap(mob, landing - tick));
  }

  MobKind dash(int from, int to, double speed) {
    return during(from, to, 1, mob -> MobActions.dash(mob, speed));
  }

  MobKind shoot(int tick, Spell spell, int count, float spread, float power) {
    return at(tick, mob -> MobActions.shoot(mob, spell, count, spread, power));
  }

  MobKind arrows(int tick, int count, float spread) {
    return at(tick, mob -> MobActions.arrows(mob, count, spread));
  }

  /** Marks the ground under the target first, so it can be dodged. */
  MobKind cast(int tick, Spell spell, int count, float power) {
    int mark = Math.max(1, tick - 16);
    at(mark, mob -> MobActions.mark(mob, count));
    return at(tick, mob -> MobActions.castAtMarks(mob, spell, power));
  }

  MobKind breath(int from, int to, double range, float arc, float power) {
    at(from, mob -> mob.playSound(ModSounds.BREATH.get(), 1, 1));
    return during(from, to, 4, mob ->
      MobActions.breath(mob, range, arc, power)
    );
  }

  MobKind pull(int from, int to, double range, double strength) {
    return during(from, to, 1, mob -> MobActions.pull(mob, range, strength));
  }

  MobKind roar(int tick) {
    return at(tick, mob -> MobActions.roar(mob, 1.1));
  }

  MobKind summon(int tick, String id, int count) {
    return at(tick, mob -> MobActions.summon(mob, id, count));
  }

  MobKind heal(int tick, float fraction) {
    return at(tick, mob -> mob.heal(mob.getMaxHealth() * fraction));
  }

  MobKind blink(int tick) {
    return at(tick, MobActions::blink);
  }

  MobKind curse(
    int tick,
    Holder<MobEffect> effect,
    double radius,
    int seconds
  ) {
    return at(tick, mob -> MobActions.curse(mob, effect, radius, seconds));
  }

  MobKind horn(int tick) {
    return at(tick, MobActions::horn);
  }

  MobKind rally(int tick) {
    return at(tick, MobActions::rally);
  }

  // ---- only the First King can do these ----

  MobKind king(int tick, Consumer<FirstKing> action) {
    return at(tick, mob -> action.accept((FirstKing) mob));
  }
}
