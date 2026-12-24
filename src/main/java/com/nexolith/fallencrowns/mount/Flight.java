package com.nexolith.fallencrowns.mount;

import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** How the big ones move through air and water: heavy, and in wide curves. */
final class Flight {

  private static final double GRIP = 0.09; // how fast they pick up speed
  private static final double RISE = 0.45;
  private static final double SPRINT = 1.6;
  private static final float LOOK_AHEAD = 10;
  private static final float TURNS_SLOWLY_AT = 22; // blocks from its goal

  /** What the rider, or the creature itself, wants to do. */
  record Wish(
    float forward,
    float side,
    float up,
    boolean fast,
    float yaw,
    float pitch
  ) {}

  /** Turns the mount and gives it its new speed. */
  static void steer(Mount mount, Wish wish) {
    MountKind kind = mount.kind();
    float off = Mth.wrapDegrees(wish.yaw() - mount.getYRot());
    float turn = Mth.clamp(off * 0.2F, -kind.turn, kind.turn);
    mount.setYRot(mount.getYRot() + turn);
    mount.yBodyRot = mount.getYRot();
    mount.yHeadRot = mount.getYRot() + Mth.clamp(off - turn, -35, 35);
    float pitch = wish.forward() > 0 ? Mth.clamp(wish.pitch(), -70, 80) : 0;
    mount.setXRot(Mth.lerp(0.16F, mount.getXRot(), pitch));

    // Downwards is faster than upwards.
    double slope = Math.sin(mount.getXRot() * Mth.DEG_TO_RAD);
    double speed = kind.glide * (wish.fast() ? SPRINT : 1) * (1 + slope * 0.35);
    Vec3 ahead = Vec3.directionFromRotation(mount.getXRot(), mount.getYRot());
    Vec3 left = Vec3.directionFromRotation(0, mount.getYRot() - 90);
    Vec3 wanted = ahead
      .scale(speed * wish.forward() * (wish.forward() > 0 ? 1 : 0.3))
      .add(left.scale(wish.side() * kind.glide * 0.35))
      .add(0, wish.up() * RISE, 0);
    mount.setDeltaMovement(mount.getDeltaMovement().lerp(wanted, GRIP));
  }

  /** The way to a place, over whatever stands in between. */
  static Wish towards(Mount mount, Vec3 goal, boolean fast) {
    Vec3 way = goal.subtract(mount.position());
    double flat = way.horizontalDistance();
    float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    float pitch = (float) -(Mth.atan2(way.y, flat) * Mth.RAD_TO_DEG);
    if (isBlocked(mount)) pitch = -60;
    // Close to it they rather hang in the air.
    if (flat < 3) {
      float up = (float) Mth.clamp(way.y * 0.3, -1, 1);
      return new Wish(0, 0, up, false, mount.getYRot(), 0);
    }
    // At full speed it would fly circles around a goal beside it.
    float off = Math.abs(Mth.wrapDegrees(yaw - mount.getYRot()));
    boolean slow = off > 50 && flat < TURNS_SLOWLY_AT;
    return new Wish(slow ? 0.35F : 1, 0, 0, fast && !slow, yaw, pitch);
  }

  private static boolean isBlocked(Mount mount) {
    Vec3 from = mount.position().add(0, mount.getBbHeight() * 0.3, 0);
    Vec3 to = from.add(
      Vec3.directionFromRotation(
        Math.max(mount.getXRot(), 0),
        mount.getYRot()
      ).scale(LOOK_AHEAD)
    );
    return (
      mount
        .level()
        .clip(
          new ClipContext(
            from,
            to,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            mount
          )
        )
        .getType() == HitResult.Type.BLOCK
    );
  }

  private Flight() {}
}
