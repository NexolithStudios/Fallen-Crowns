package com.nexolith.fallencrowns.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Walks up to the target and lets the creature pick its attacks. */
final class FightGoal extends Goal {

  private final RealmMob mob;
  private int repath;

  FightGoal(RealmMob mob) {
    this.mob = mob;
    setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
  }

  @Override
  public boolean canUse() {
    LivingEntity target = mob.getTarget();
    return target != null && target.isAlive();
  }

  @Override
  public void stop() {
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

    double near = mob.getBbWidth() / 2 + 1.2;
    if (sees && mob.distanceTo(target) < near) {
      mob.getNavigation().stop();
      mob.faceTarget(20);
    } else if (--repath <= 0) {
      repath = 6;
      mob.getNavigation().moveTo(target, 1.15);
    }
  }
}
