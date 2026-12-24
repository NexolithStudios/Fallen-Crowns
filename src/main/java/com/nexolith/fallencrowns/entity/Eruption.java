package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A slice of the floor that glows for a while and then burns. */
public final class Eruption {

  public static final int BURNING = 32;
  private static final int HIT_EVERY = 8;

  public final Vec3 center;
  public final Realm realm;

  /** In degrees, like the yaw of an entity. */
  public final float from;
  public final float width;
  public final float radius;
  public final int warning;
  private int age;

  public Eruption(
    Vec3 center,
    Realm realm,
    float from,
    float width,
    float radius,
    int warning
  ) {
    this.center = center;
    this.realm = realm;
    this.from = from;
    this.width = width;
    this.radius = radius;
    this.warning = warning;
  }

  private boolean contains(Vec3 pos) {
    Vec3 out = pos.subtract(center);
    if (out.y < -1 || out.y > 2.5 || out.horizontalDistance() > radius) {
      return false;
    }
    double yaw = Mth.atan2(-out.x, out.z) * Mth.RAD_TO_DEG;
    return Mth.positiveModulo(yaw - from, 360) < width;
  }

  /** On the server. True once it is over. */
  boolean tick(RealmMob owner) {
    int burning = ++age - warning;
    if (burning < 0 || !(owner.level() instanceof ServerLevel level)) {
      return false;
    }
    Vec3 middle = center.add(
      Vec3.directionFromRotation(0, from + width / 2).scale(radius * 0.6)
    );
    if (burning == 0) {
      level.playSound(
        null,
        middle.x,
        middle.y,
        middle.z,
        ModSounds.ERUPTION.get(),
        owner.getSoundSource(),
        2,
        1
      );
    }
    if (burning % HIT_EVERY == 0) {
      AABB box = new AABB(center, center).inflate(radius, 3, radius);
      for (LivingEntity target : level.getEntitiesOfClass(
        LivingEntity.class,
        box,
        target -> contains(target.position()) && owner.canStrike(target)
      )) {
        owner.strike(target, 0.35F, 0);
        level.sendParticles(
          ModParticles.of(realm, "spark"),
          target.getX(),
          target.getY(0.5),
          target.getZ(),
          14,
          0.3,
          0.5,
          0.3,
          0.1
        );
      }
    }
    return burning >= BURNING;
  }
}
