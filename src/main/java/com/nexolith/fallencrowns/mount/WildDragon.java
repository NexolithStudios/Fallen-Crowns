package com.nexolith.fallencrowns.mount;

import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The mind of a wild dragon. It sleeps on its nest, warns whoever comes too
 * close, fights on the ground and from the air, and goes home again.
 */
final class WildDragon {

  private static final double WAKES_AT = 13;
  private static final double SNEAKED_UP_AT = 4.5;
  private static final double GIVES_UP_AT = 80; // from its nest
  private static final int WARNING_TICKS = 70;
  private static final int PASSES = 3;
  private static final float FALLS_AT = 0.08F; // of its health, in the air

  private enum Mood {
    ASLEEP,
    WARNING,
    FIGHTING,
    CLIMBING,
    DIVING,
    LANDING,
    GOING_HOME,
  }

  private final Dragon dragon;

  @Nullable
  private Mood mood;

  @Nullable
  private Vec3 spot; // where the next dive starts or ends

  private int time;
  private int groundTicks;
  private int passes;
  private float hurtInTheAir;

  WildDragon(Dragon dragon) {
    this.dragon = dragon;
  }

  private void feel(Mood next) {
    mood = next;
    time = 0;
    dragon.setAggressive(
      switch (next) {
        case FIGHTING, CLIMBING, DIVING, LANDING -> true;
        case ASLEEP, WARNING, GOING_HOME -> false;
      }
    );
  }

  void tick() {
    if (mood == null) {
      if (dragon.home() == null) dragon.setHome(dragon.blockPosition());
      feel(dragon.isAsleep() ? Mood.ASLEEP : Mood.GOING_HOME);
    }
    time++;
    switch (mood) {
      case ASLEEP -> sleep();
      case WARNING -> warn();
      case FIGHTING -> fight();
      case CLIMBING -> climb();
      case DIVING -> dive();
      case LANDING -> land();
      case GOING_HOME -> goHome();
    }
  }

  // ---- sleeping ----

  private void sleep() {
    if (!dragon.isAsleep()) dragon.setAsleep(true);
    if (time % 10 != 0) return;
    if (dragon.getHealth() < dragon.getMaxHealth()) {
      dragon.heal(dragon.getMaxHealth() * 0.01F);
    }
    Player player = intruder(WAKES_AT);
    if (player == null) return;
    boolean sneaks = player.isShiftKeyDown() || player.isInvisible();
    if (sneaks && dragon.distanceTo(player) > SNEAKED_UP_AT) return;
    dragon.setAsleep(false);
    feel(Mood.WARNING);
  }

  // One roar and a long look. Then it means it.
  private void warn() {
    Player player = intruder(WAKES_AT + 9);
    if (player != null) dragon.turnTo(player.position(), 6);
    if (time == 8) {
      dragon.triggerAnim("main", "roar");
    } else if (time == 24) {
      dragon.playSound(dragon.kind().roar.get(), 3, 0.8F);
    } else if (time > WARNING_TICKS) {
      if (player == null) feel(Mood.GOING_HOME);
      else wake(player);
    }
  }

  @Nullable
  private Player intruder(double range) {
    Player player = dragon.level().getNearestPlayer(dragon, range);
    return player == null || player.isCreative() ? null : player;
  }

  void wake(LivingEntity enemy) {
    if (enemy instanceof Player player && player.isCreative()) return;
    boolean slept = dragon.isAsleep();
    dragon.setAsleep(false);
    dragon.setTarget(enemy);
    if (slept) dragon.playSound(dragon.kind().roar.get(), 3, 0.9F);
    groundTicks = 0;
    feel(Mood.FIGHTING);
  }

  void onHurt(DamageSource source, float amount) {
    if (dragon.isFlying()) hurtInTheAir += amount;
    if (
      source.getEntity() instanceof LivingEntity enemy &&
      enemy != dragon &&
      (dragon.getTarget() == null || dragon.getRandom().nextInt(4) == 0)
    ) {
      if (dragon.getTarget() == null) wake(enemy);
      else dragon.setTarget(enemy);
    }
  }

  // ---- fighting ----

  @Nullable
  private LivingEntity target() {
    LivingEntity target = dragon.getTarget();
    if (
      target == null ||
      !target.isAlive() ||
      (dragon.home() != null &&
        target.distanceToSqr(Vec3.atCenterOf(dragon.home())) >
          GIVES_UP_AT * GIVES_UP_AT)
    ) {
      dragon.setTarget(null);
      feel(Mood.GOING_HOME);
      return null;
    }
    return target;
  }

  // The goal does the biting. Here it only decides when to take off.
  private void fight() {
    LivingEntity target = target();
    if (target == null) return;
    if (dragon.isFlying()) {
      dragon.land();
      return;
    }
    groundTicks++;
    boolean outOfReach =
      dragon.distanceTo(target) > 9 && dragon.getNavigation().isDone();
    if (outOfReach) groundTicks += 5;
    if (groundTicks < 320 || dragon.isBusy() || dragon.isBreathing()) return;
    if (!dragon.level().canSeeSky(dragon.blockPosition().above(3))) return;
    groundTicks = 0;
    passes = 0;
    hurtInTheAir = 0;
    spot = null;
    feel(Mood.CLIMBING);
  }

  /** Up, and far enough away for the next dive. */
  private void climb() {
    LivingEntity target = target();
    if (target == null || isHitOutOfTheSky()) return;
    if (spot == null) {
      float turn = dragon.getYRot() + dragon.getRandom().nextInt(-70, 71);
      Vec3 way = Vec3.directionFromRotation(0, turn).scale(24);
      spot = target.position().add(way).add(0, 15, 0);
    }
    dragon.flyTo(spot, true);
    if (dragon.position().distanceTo(spot) > 8 && time < 120) return;
    if (++passes > PASSES) {
      feel(Mood.LANDING);
      return;
    }
    Vec3 way = target.position().subtract(dragon.position());
    spot = target
      .position()
      .add(way.multiply(1, 0, 1).normalize().scale(18))
      .add(0, 11, 0);
    feel(Mood.DIVING);
  }

  /** Low over its target, breathing all the way, and up again behind it. */
  private void dive() {
    LivingEntity target = target();
    if (target == null || isHitOutOfTheSky()) return;
    Vec3 on = spot.subtract(target.position()).multiply(1, 0, 1);
    Vec3 here = dragon.position().subtract(target.position());
    boolean over = here.multiply(1, 0, 1).dot(on.normalize()) > -2;
    double distance = here.length();
    if (over) dragon.flyTo(spot, true);
    else dragon.flyTo(target.position().add(0, 4.5, 0), distance > 30);
    if (
      !over &&
      distance < dragon.breathRange() * 1.4 &&
      dragon.isAhead(target, 80)
    ) dragon.breatheFor(3);
    if (dragon.position().distanceTo(spot) > 7 && time < 110) return;
    spot = null;
    feel(Mood.CLIMBING);
  }

  // Enough arrows bring it down, and then it needs a moment.
  private boolean isHitOutOfTheSky() {
    if (hurtInTheAir < dragon.getMaxHealth() * FALLS_AT) return false;
    dragon.setDeltaMovement(dragon.getDeltaMovement().add(0, -0.5, 0));
    dragon.playSound(dragon.kind().hurt.get(), 3, 0.7F);
    dragon.land();
    feel(Mood.LANDING);
    return true;
  }

  private void land() {
    LivingEntity target = target();
    if (target == null) return;
    boolean falls = hurtInTheAir >= dragon.getMaxHealth() * FALLS_AT;
    if (!dragon.isFlying()) {
      if (falls) dragon.triggerAnim("main", "stagger");
      dragon.rest(falls ? 50 : 10);
      hurtInTheAir = 0;
      feel(Mood.FIGHTING);
      return;
    }
    Vec3 way = dragon.position().subtract(target.position());
    Vec3 near = target
      .position()
      .add(way.multiply(1, 0, 1).normalize().scale(6))
      .add(0, 3, 0);
    boolean there = dragon.position().subtract(near).horizontalDistance() < 4;
    if (falls || there || time > 200) dragon.land();
    else dragon.flyTo(near, false);
  }

  // ---- and home again ----

  private void goHome() {
    if (time % 10 == 0) dragon.heal(dragon.getMaxHealth() * 0.01F);
    Vec3 home = Vec3.atBottomCenterOf(dragon.home());
    double flat = dragon.position().subtract(home).horizontalDistance();
    if (flat < 3 && !dragon.isFlying()) {
      dragon.getNavigation().stop();
      if (time > 60) feel(Mood.ASLEEP);
    } else if (dragon.isFlying()) {
      if (flat < 4) dragon.land();
      else dragon.flyTo(home.add(0, Mth.clamp(flat * 0.5, 3, 14), 0), false);
    } else if (flat > 12 || time > 200) {
      time = 0;
      int ground = dragon
        .level()
        .getHeight(
          Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
          dragon.getBlockX(),
          dragon.getBlockZ()
        );
      if (dragon.getY() >= ground - 2) dragon.flyTo(home.add(0, 8, 0), false);
    } else if (time % 20 == 1) {
      dragon.getNavigation().moveTo(home.x, home.y, home.z, 1.3);
    }
  }
}
