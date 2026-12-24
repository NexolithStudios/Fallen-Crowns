package com.nexolith.fallencrowns.mount;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Stays close to its hero. Winged ones take to the air when it gets far. */
final class FollowHeroGoal extends Goal {

  private static final double FAR = 28;
  private static final double LOST = 72;

  private final Mount mount;
  private int repath;

  FollowHeroGoal(Mount mount) {
    this.mount = mount;
    setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
  }

  @Override
  public boolean canUse() {
    return isNeeded(close() + 4);
  }

  @Override
  public boolean canContinueToUse() {
    return mount.isFlying() || isNeeded(close());
  }

  // Head and tail reach far, so the big ones keep their distance.
  private double close() {
    return 4 + mount.getBbWidth() * 2.2;
  }

  private boolean isNeeded(double distance) {
    LivingEntity hero = mount.getOwner();
    return (
      mount.follows() &&
      hero != null &&
      !hero.isSpectator() &&
      hero.level() == mount.level() &&
      mount.distanceTo(hero) > distance
    );
  }

  @Override
  public void stop() {
    mount.getNavigation().stop();
    mount.land();
  }

  @Override
  public boolean requiresUpdateEveryTick() {
    return true;
  }

  @Override
  public void tick() {
    LivingEntity hero = mount.getOwner();
    if (hero == null || !mount.follows()) {
      mount.land();
      return;
    }
    double distance = mount.distanceTo(hero);
    if (distance > LOST) {
      mount.tryToTeleportToOwner();
      return;
    }
    if (mount.kind().flies() && isBetterInTheAir(hero, distance)) {
      mount.getNavigation().stop();
      mount.flyTo(besides(hero), distance > FAR);
      return;
    }
    mount.land();
    if (mount.isFlying()) return;
    mount.getLookControl().setLookAt(hero, 10, 40);
    if (--repath > 0) return;
    repath = 10;
    boolean found = mount.getNavigation().moveTo(hero, 1.35);
    if (!found && distance > FAR && !mount.kind().flies()) {
      mount.tryToTeleportToOwner();
    }
  }

  private boolean isBetterInTheAir(LivingEntity hero, double distance) {
    boolean high =
      hero.isFallFlying() ||
      (!hero.onGround() && hero.isPassenger()) ||
      Math.abs(hero.getY() - mount.getY()) > 7;
    return high || distance > (mount.isFlying() ? close() + 3 : FAR);
  }

  /** A bit above and behind, where it doesn't land on anyone's head. */
  private Vec3 besides(LivingEntity hero) {
    Vec3 back = Vec3.directionFromRotation(0, hero.getYRot() + 130).scale(
      close()
    );
    double up = hero.onGround() ? 2 : 5;
    return hero.position().add(back).add(0, up, 0);
  }
}
