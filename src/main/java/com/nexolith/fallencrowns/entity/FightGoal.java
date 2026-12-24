package com.nexolith.fallencrowns.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** Walks up to the target and lets the creature pick its attacks. */
final class FightGoal extends Goal {

  /** Casters stop walking up at the first distance and back off at the other. */
  private static final double CASTING_RANGE = 9;
  private static final double TOO_CLOSE = 5;

  private final RealmMob mob;
  private final boolean keepsAway;
  private int repath;
  private boolean backingOff;

  FightGoal(RealmMob mob, boolean keepsAway) {
    this.mob = mob;
    this.keepsAway = keepsAway;
    setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
  }

  @Override
  public boolean canUse() {
    LivingEntity target = mob.getTarget();
    return target != null && target.isAlive();
  }

  // The music starts and ends with it.
  @Override
  public void start() {
    mob.setAggressive(true);
  }

  @Override
  public void stop() {
    mob.setAggressive(false);
    mob.getNavigation().stop();
  }

  @Override
  public boolean requiresUpdateEveryTick() {
    return true;
  }

  @Override
  public void tick() {
    LivingEntity target = mob.getTarget();
    if (target == null || mob.isBusy()) return;

    mob.getLookControl().setLookAt(target, 30, 30);
    boolean sees = mob.getSensing().hasLineOfSight(target);
    if (!mob.isPausing() && sees && mob.tryAttack(target)) return;

    double distance = mob.distanceTo(target);
    if (sees && keepsAway && distance < CASTING_RANGE) {
      keepAway(target, distance);
      return;
    }
    double near = mob.getBbWidth() / 2 + 1.2;
    if (sees && distance < near) {
      mob.getNavigation().stop();
      mob.faceTarget(20);
    } else if (--repath <= 0) {
      repath = 6;
      mob.getNavigation().moveTo(target, 1.15);
    }
  }

  private void keepAway(LivingEntity target, double distance) {
    if (backingOff && !mob.getNavigation().isDone()) return;
    Vec3 spot =
      distance < TOO_CLOSE
        ? DefaultRandomPos.getPosAway(mob, 10, 4, target.position())
        : null;
    backingOff =
      spot != null && mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.15);
    if (backingOff) return;
    mob.getNavigation().stop();
    mob.faceTarget(20);
  }
}
