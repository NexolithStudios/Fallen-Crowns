package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.net.ToastPayload;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** What happens when an attack lands. Everything here runs on the server. */
final class MobActions {

  private static final float ARROW_SPEED = 1.8F;

  static void hit(RealmMob mob, double range, float arc, float power) {
    mob.playSound(
      mob.kind().rank == Rank.MOB
        ? ModSounds.SWING.get()
        : ModSounds.SWING_HEAVY.get(),
      1,
      mob.kind().isBoss() ? 0.8F : 1
    );
    Vec3 look = mob.facing();
    double limit = Math.cos(Math.toRadians(arc / 2));
    for (LivingEntity target : near(mob, range)) {
      Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1);
      boolean close = way.length() < 0.8 + mob.getBbWidth() / 2;
      if (close || look.dot(way.normalize()) >= limit) {
        mob.strike(target, power, 0.4);
      }
    }
  }

  static void slam(RealmMob mob, double radius, float power) {
    Vec3 center = mob
      .position()
      .add(mob.facing().scale(mob.getBbWidth() / 2 + radius * 0.4));
    SpellEntity.show(Spell.SHOCKWAVE, mob.realm(), mob, center);
    mob.playSound(
      mob.kind().rank == Rank.MOB
        ? ModSounds.HIT_HEAVY.get()
        : ModSounds.SLAM.get(),
      1,
      mob.kind().isBoss() ? 0.9F : 1.1F
    );
    for (LivingEntity target : near(mob, radius * 1.5 + mob.getBbWidth())) {
      double distance = target.position().subtract(center).horizontalDistance();
      if (distance > radius + target.getBbWidth() / 2) continue;
      if (!mob.strike(target, power, 0.5)) continue;
      target.push(0, 0.35, 0);
      target.hurtMarked = true;
    }
  }

  static void leap(RealmMob mob, int airTicks) {
    LivingEntity target = mob.getTarget();
    Vec3 way =
      target == null
        ? mob.facing().scale(5)
        : target.position().subtract(mob.position());
    double reach = (1 - Math.pow(0.91, airTicks)) / 0.09;
    double limit = Math.min(1, 14 / Math.max(1, way.horizontalDistance()));
    mob.setDeltaMovement(
      (way.x * limit) / reach,
      0.042 * airTicks,
      (way.z * limit) / reach
    );
    mob.hasImpulse = true;
  }

  static void dash(RealmMob mob, double speed) {
    Vec3 way = mob.facing().scale(speed);
    mob.setDeltaMovement(way.x, mob.getDeltaMovement().y, way.z);
    mob.hasImpulse = true;
  }

  static void shoot(
    RealmMob mob,
    Spell spell,
    int count,
    float spread,
    float power
  ) {
    LivingEntity target = mob.getTarget();
    Vec3 aim =
      target == null
        ? mob.facing()
        : target
            .position()
            .add(0, target.getBbHeight() * 0.6, 0)
            .subtract(mob.getEyePosition());
    for (int i = 0; i < count; i++) {
      float turn = (i - (count - 1) / 2F) * spread * Mth.DEG_TO_RAD;
      SpellEntity.shoot(
        spell,
        mob.realm(),
        mob,
        aim.yRot(turn),
        mob.damage(power)
      );
    }
  }

  /** Ordinary arrows. The farther away you are, the higher they aim. */
  static void arrows(RealmMob mob, int count, float spread) {
    LivingEntity target = mob.getTarget();
    if (target == null) return;
    for (int i = 0; i < count; i++) {
      RealmArrow arrow = new RealmArrow(
        mob.level(),
        mob,
        new ItemStack(ModItems.get("iron_arrow")),
        null,
        null
      );
      Vec3 aim = target
        .position()
        .add(0, target.getBbHeight() * 0.4, 0)
        .subtract(arrow.position())
        .yRot((i - (count - 1) / 2F) * spread * Mth.DEG_TO_RAD);
      double lift = aim.horizontalDistance() * 0.16;
      arrow.setBaseDamage(mob.damage(1) / ARROW_SPEED);
      arrow.shoot(aim.x, aim.y + lift, aim.z, ARROW_SPEED, 5);
      mob.level().addFreshEntity(arrow);
    }
    mob.playSound(ModSounds.BOW.get(), 1, 1);
  }

  static void mark(RealmMob mob, int count) {
    mob.marks.clear();
    LivingEntity target = mob.getTarget();
    Vec3 center = target == null ? mob.position() : target.position();
    for (int i = 0; i < count; i++) {
      double angle = mob.getRandom().nextDouble() * Math.PI * 2;
      double away = i == 0 ? 0 : 3 + mob.getRandom().nextDouble() * 4;
      Vec3 at = SpellEntity.ground(
        mob.level(),
        center.add(Math.cos(angle) * away, 1, Math.sin(angle) * away)
      );
      mob.marks.add(at);
      SpellEntity.show(Spell.MAGIC_CIRCLE, mob.realm(), mob, at);
    }
  }

  static void castAtMarks(RealmMob mob, Spell spell, float power) {
    for (Vec3 at : mob.marks) {
      SpellEntity.place(
        mob.level(),
        spell,
        mob.realm(),
        mob,
        at,
        mob.damage(power)
      );
    }
  }

  static void breath(RealmMob mob, double range, float arc, float power) {
    Vec3 look = mob.facing();
    Vec3 mouth = mob.getEyePosition().add(look.scale(mob.getBbWidth() * 0.6));
    if (mob.level() instanceof ServerLevel level) {
      for (double far = 1; far < range; far += 0.8) {
        Vec3 at = mouth.add(look.scale(far)).subtract(0, far * 0.18, 0);
        double wide = far * Math.tan(Math.toRadians(arc / 2)) * 0.5;
        level.sendParticles(
          ModParticles.of(mob.realm(), "wisp"),
          at.x,
          at.y,
          at.z,
          4,
          wide,
          wide * 0.5,
          wide,
          0.02
        );
      }
    }
    double limit = Math.cos(Math.toRadians(arc / 2));
    for (LivingEntity target : near(mob, range)) {
      Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1);
      if (look.dot(way.normalize()) >= limit) mob.strike(target, power, 0.1);
    }
  }

  static void pull(RealmMob mob, double range, double strength) {
    for (LivingEntity target : near(mob, range)) {
      Vec3 way = mob.position().subtract(target.position());
      if (way.horizontalDistance() < mob.getBbWidth() / 2 + 1) continue;
      target.push(way.normalize().scale(strength).multiply(1, 0.2, 1));
      target.hurtMarked = true;
    }
  }

  static void roar(RealmMob mob, double strength) {
    mob.playSound(ModSounds.ROAR.get(), 1, mob.kind().isBoss() ? 0.85F : 1.1F);
    for (LivingEntity target : near(mob, 7)) {
      target.knockback(
        strength,
        mob.getX() - target.getX(),
        mob.getZ() - target.getZ()
      );
      target.hurtMarked = true;
    }
  }

  static void summon(RealmMob mob, String id, int count) {
    if (!(mob.level() instanceof ServerLevel level)) return;
    long helpers = level
      .getEntitiesOfClass(RealmMob.class, mob.getBoundingBox().inflate(24))
      .stream()
      .filter(other -> other.kind().id.equals(id))
      .count();
    if (helpers >= 6) return;
    for (int i = 0; i < count; i++) {
      double angle = mob.getRandom().nextDouble() * Math.PI * 2;
      Vec3 at = SpellEntity.ground(
        level,
        mob.position().add(Math.cos(angle) * 4, 1.5, Math.sin(angle) * 4)
      );
      SpellEntity.show(Spell.MAGIC_CIRCLE, mob.realm(), mob, at);
      RealmMob helper = ModEntities.mob(id).create(level);
      if (helper == null) continue;
      helper.moveTo(at.x, at.y, at.z, mob.getYRot(), 0);
      helper.finalizeSpawn(
        level,
        level.getCurrentDifficultyAt(helper.blockPosition()),
        MobSpawnType.MOB_SUMMONED,
        null
      );
      helper.setTarget(mob.getTarget());
      level.addFreshEntity(helper);
    }
  }

  static void blink(RealmMob mob) {
    LivingEntity target = mob.getTarget();
    if (target == null) return;
    Vec3 spot = mob.kind().keepsAway()
      ? DefaultRandomPos.getPosAway(mob, 12, 4, target.position())
      : null;
    if (spot == null || !isOpen(target, spot)) {
      Vec3 look = Vec3.directionFromRotation(0, target.getYRot());
      spot = target.position().subtract(look.scale(3));
    }
    mob.playSound(ModSounds.cast(Realm.VOID), 1, 1);
    if (
      !isOpen(target, spot) || !mob.randomTeleport(spot.x, spot.y, spot.z, true)
    ) {
      mob.randomTeleport(target.getX(), target.getY(), target.getZ(), true);
    }
    mob.faceTarget(360);
  }

  // Not through a wall, or a boss would leave its own hall.
  private static boolean isOpen(LivingEntity target, Vec3 spot) {
    return (
      target
        .level()
        .clip(
          new ClipContext(
            target.getEyePosition(),
            spot.add(0, 1, 0),
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            target
          )
        )
        .getType() == HitResult.Type.MISS
    );
  }

  static void curse(
    RealmMob mob,
    Holder<MobEffect> effect,
    double radius,
    int seconds
  ) {
    for (LivingEntity target : near(mob, radius)) {
      target.addEffect(new MobEffectInstance(effect, seconds * 20), mob);
    }
    if (mob.level() instanceof ServerLevel level) {
      level.sendParticles(
        ModParticles.of(mob.realm(), "wisp"),
        mob.getX(),
        mob.getY(0.6),
        mob.getZ(),
        60,
        radius * 0.4,
        0.6,
        radius * 0.4,
        0.05
      );
    }
  }

  /** The Horn Knight's horn: the whole castle hears where you are. */
  static void horn(RealmMob mob) {
    mob.playSound(ModSounds.HORN.get(), 1, 1);
    for (Player player : mob
      .level()
      .getEntitiesOfClass(Player.class, mob.getBoundingBox().inflate(40))) {
      player.addEffect(new MobEffectInstance(ModEffects.HUNTED, 600));
      if (player instanceof ServerPlayer server) {
        PacketDistributor.sendToPlayer(
          server,
          new ToastPayload("horn_sounded", mob.realm().id)
        );
      }
    }
    gather(mob);
  }

  static void rally(RealmMob mob) {
    if (mob.kind().bandit) mob.playSound(ModSounds.HORN.get(), 1, 1.25F);
    else mob.playSound(ModSounds.HOWL.get(), 1, 1);
    gather(mob);
  }

  private static void gather(RealmMob mob) {
    LivingEntity target = mob.getTarget();
    for (RealmMob friend : mob
      .level()
      .getEntitiesOfClass(RealmMob.class, mob.getBoundingBox().inflate(32))) {
      friend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160));
      if (friend.getTarget() == null && !friend.isDormant()) {
        friend.setTarget(target);
      }
    }
  }

  private static List<LivingEntity> near(RealmMob mob, double range) {
    return mob
      .level()
      .getEntitiesOfClass(
        LivingEntity.class,
        mob.getBoundingBox().inflate(range, 2, range),
        target ->
          mob.canStrike(target) &&
          target.position().subtract(mob.position()).horizontalDistance() <=
            range + (target.getBbWidth() + mob.getBbWidth()) / 2
      );
  }

  private MobActions() {}
}
