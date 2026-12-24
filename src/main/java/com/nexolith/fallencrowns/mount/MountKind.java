package com.nexolith.fallencrowns.mount;

import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.sound.Voice;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;

/** What each creature you can ride is good at. */
public final class MountKind {

  private static final Map<String, MountKind> ALL = new LinkedHashMap<>();

  // @formatter:off
  public static final MountKind DRAGON = new MountKind("dragon", Movement.FLY, 1.75F, 2.1F, 120, 9)
    .seat(2.32F, 0.1F, 2).walks(0.27, 0).gait(1.26, 4.14).moves(0.8, 5).dives()
    .attack("attack_bite", 22, 9, 4.6, 80, 1.15F)
    .attack("attack_claw", 24, 12, 4, 140, 1)
    .attack("attack_tail", 30, 15, 5.5, 360, 0.8F)
    .voice(Voice.DRAGON.ambient, Voice.DRAGON.hurt, ModSounds.ROAR, 1.1F);

  public static final MountKind GRYPHON = new MountKind("gryphon", Movement.FLY, 1.4F, 2.1F, 60, 7)
    .size(0.62F).seat(1.76F, -0.2F, 1).walks(0.3, 0).gait(1, 3.3).moves(1, 8)
    .attack("attack_peck", 22, 11, 3, 80, 1.1F)
    .attack("attack_claw", 28, 14, 3, 140, 1)
    .tamedIn(5).foes()
    .voice(Voice.GRYPHON.ambient, Voice.GRYPHON.hurt, Voice.GRYPHON.ambient, 1);

  public static final MountKind ROYAL_ELK = new MountKind("royal_elk", Movement.WALK, 1.3F, 2.2F, 45, 6)
    .size(0.85F).seat(1.88F, -0.07F, 1).walks(0.36, 1).gait(1.33, 4.7)
    .attack("attack_antlers", 20, 10, 2.8, 90, 1.1F)
    .attack("attack_kick", 20, 10, 2.4, 70, 1)
    .tamedIn(4).shy()
    .voice(Voice.ELK.ambient, Voice.ELK.hurt, Voice.ELK.ambient, 1);

  public static final MountKind FROST_BEAR = new MountKind("frost_bear", Movement.WALK, 1.7F, 1.9F, 90, 9)
    .size(0.9F).seat(1.72F, -0.03F, 2).walks(0.3, 0.6).gait(0.9, 3)
    .attack("attack_swipe", 22, 10, 3, 140, 1)
    .attack("attack_bite", 20, 9, 2.8, 70, 1.15F)
    .attack("attack_slam", 34, 19, 3.6, 360, 1.5F)
    .tamedIn(5).foes()
    .voice(() -> SoundEvents.POLAR_BEAR_AMBIENT, () -> SoundEvents.POLAR_BEAR_HURT, () -> SoundEvents.POLAR_BEAR_WARNING, 0.8F);

  public static final MountKind HIPPOCAMP = new MountKind("hippocamp", Movement.SWIM, 1.3F, 1.9F, 50, 6)
    .size(0.85F).seat(1.63F, -0.03F, 1).walks(0.12, 0.5).gait(1.2, 9).moves(0.55, 7)
    .attack("attack_ram", 20, 9, 3, 80, 1.1F)
    .attack("attack_tail", 24, 13, 3.4, 360, 0.9F)
    .tamedIn(4).shy()
    .voice(() -> SoundEvents.DOLPHIN_AMBIENT, () -> SoundEvents.DOLPHIN_HURT, () -> SoundEvents.DOLPHIN_PLAY, 0.8F);

  // @formatter:on

  public enum Movement {
    WALK,
    FLY,
    SWIM,
  }

  /** One blow: how long it takes, when it lands and what it reaches. */
  public record Blow(
    String animation,
    int length,
    int hitTick,
    double range,
    float arc,
    float power
  ) {}

  public final String id;
  public final Movement movement;
  public final float width;
  public final float height;
  public final double health;
  public final double damage;
  public final List<Blow> blows = new ArrayList<>();

  public float size = 1;
  float seatUp;
  float seatBack;
  int seats = 1;
  double walk;
  double jump;
  double walkPace;
  double runPace;
  double glide; // blocks per tick, through the air or the water
  float turn; // degrees per tick while it does that
  int tameChance;
  boolean dives;
  boolean shy;
  boolean fightsBack;
  Supplier<SoundEvent> ambient;
  Supplier<SoundEvent> hurt;
  Supplier<SoundEvent> roar;
  float pitch;

  private MountKind(
    String id,
    Movement movement,
    float width,
    float height,
    double health,
    double damage
  ) {
    this.id = id;
    this.movement = movement;
    this.width = width;
    this.height = height;
    this.health = health;
    this.damage = damage;
    ALL.put(id, this);
  }

  public static Iterable<MountKind> all() {
    return ALL.values();
  }

  public static MountKind of(EntityType<?> type) {
    return ALL.get(EntityType.getKey(type).getPath());
  }

  public boolean flies() {
    return movement == Movement.FLY;
  }

  public boolean swims() {
    return movement == Movement.SWIM;
  }

  /** How big the model is drawn. */
  private MountKind size(float size) {
    this.size = size;
    return this;
  }

  private MountKind seat(float up, float back, int seats) {
    seatUp = up;
    seatBack = back;
    this.seats = seats;
    return this;
  }

  private MountKind walks(double speed, double jump) {
    walk = speed;
    this.jump = jump;
    return this;
  }

  /** Blocks per second at which the steps of the animations fit. */
  private MountKind gait(double walk, double run) {
    walkPace = walk;
    runPace = run;
    return this;
  }

  private MountKind moves(double speed, float turn) {
    glide = speed;
    this.turn = turn;
    return this;
  }

  private MountKind dives() {
    dives = true;
    return this;
  }

  private MountKind attack(
    String animation,
    int length,
    int hitTick,
    double range,
    float arc,
    float power
  ) {
    blows.add(new Blow(animation, length, hitTick, range, arc, power));
    return this;
  }

  /** One meal in this many wins it over. */
  private MountKind tamedIn(int meals) {
    tameChance = meals;
    return this;
  }

  private MountKind shy() {
    shy = true;
    return this;
  }

  private MountKind foes() {
    fightsBack = true;
    return this;
  }

  private MountKind voice(
    Supplier<SoundEvent> ambient,
    Supplier<SoundEvent> hurt,
    Supplier<SoundEvent> roar,
    float pitch
  ) {
    this.ambient = ambient;
    this.hurt = hurt;
    this.roar = roar;
    this.pitch = pitch;
    return this;
  }
}
