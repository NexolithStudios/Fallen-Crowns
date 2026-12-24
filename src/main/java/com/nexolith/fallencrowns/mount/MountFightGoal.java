package com.nexolith.fallencrowns.mount;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Runs up to its target and strikes. */
final class MountFightGoal extends Goal {

  private static final double TOO_FAR = 40; // from its hero

  private final Mount mount;
  private int repath;

  MountFightGoal(Mount mount) {
    this.mount = mount;
    setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
  }

  @Override
  public boolean canUse() {
    LivingEntity target = mount.getTarget();
    if (target == null || !target.isAlive() || mount.isVehicle()) return false;
    if (mount.isOrderedToSit() || mount.isFlying()) return false;
    LivingEntity hero = mount.getOwner();
    if (hero != null && mount.distanceTo(hero) > TOO_FAR) {
      mount.setTarget(null);
      return false;
    }
    return true;
  }

  @Override
  public void stop() {
    mount.getNavigation().stop();
  }

  @Override
  public boolean requiresUpdateEveryTick() {
    return true;
  }

  @Override
  public void tick() {
    LivingEntity target = mount.getTarget();
    if (target == null) return;
    mount.getLookControl().setLookAt(target, 30, 30);
    if (mount.isBusy()) {
      mount.getNavigation().stop();
      return;
    }
    double gap =
      mount.distanceTo(target) - (mount.getBbWidth() + target.getBbWidth()) / 2;
    if (mount.fight(target, gap)) return;
    if (gap < mount.reach() * 0.8) {
      mount.getNavigation().stop();
      mount.turnTo(target.position(), 12);
      mount.strike(target);
    } else if (--repath <= 0) {
      repath = 6;
      mount.getNavigation().moveTo(target, 1.5);
    }
  }
}
