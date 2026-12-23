package com.nexolith.fallencrowns.power;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.magic.Casting;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.particle.ModParticles;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** What the eight crown powers do. */
final class PowerUses {

  /** Players in the air on their way to a slam, and what lands with them. */
  static final Map<ServerPlayer, Landing> LANDINGS = new WeakHashMap<>();

  /** Players breathing fire, and for how many more ticks. */
  static final Map<ServerPlayer, Integer> BREATHS = new WeakHashMap<>();

  record Landing(Power power, int until) {}

  static boolean use(ServerPlayer player, Power power) {
    if (
      player.isSpectator() || player.hasEffect(Stagger.STAGGERED)
    ) return false;
    return switch (power) {
      case GROUND_SLAM -> leap(
        player,
        power,
        "power_ground_slam_leap",
        1.05,
        0.5
      );
      case STORM_DIVE -> leap(player, power, "power_storm_dive", 0.85, 1.3);
      case DRAGON_BREATH -> breathe(player);
      case VOID_STEP -> step(player);
      case TIDE_CALL -> Casting.begin(
        player,
        "power_tide_call",
        26,
        16,
        PowerUses::callTide
      );
      case WINTER_HOWL -> Casting.begin(
        player,
        "power_winter_howl",
        32,
        10,
        PowerUses::howl
      );
      case BRIAR_EMBRACE -> Casting.begin(
        player,
        "power_briar_embrace",
        28,
        14,
        PowerUses::embrace
      );
      case SOLAR_JUDGEMENT -> Casting.begin(
        player,
        "power_solar_judgement",
        30,
        19,
        PowerUses::judge
      );
      default -> Arts.use(player, power);
    };
  }

  private static boolean leap(
    ServerPlayer player,
    Power power,
    String animation,
    double up,
    double forward
  ) {
    if (!player.onGround()) return false;
    Vec3 look = Vec3.directionFromRotation(0, player.getYRot()).scale(forward);
    player.setDeltaMovement(look.x, up, look.z);
    player.hurtMarked = true;
    LANDINGS.put(player, new Landing(power, player.tickCount + 80));
    ModNetwork.animate(player, animation, 16, false);
    play(player, SoundEvents.RAVAGER_STEP, 0.6F);
    return true;
  }

  /** The player from a leap touched the ground. */
  static void land(ServerPlayer player, Power power) {
    Realm realm = power.realm();
    ModNetwork.animate(player, "power_ground_slam_land", 22, false);
    SpellEntity.show(Spell.SHOCKWAVE, realm, player, player.position());
    play(player, SoundEvents.GENERIC_EXPLODE.value(), 0.8F);
    if (power == Power.STORM_DIVE) {
      play(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2F);
    }
    for (LivingEntity target : around(player, 5.5)) {
      hurt(player, target, 14, 1.2F);
      realm.strike(target, 2);
      Stagger.hit(target, 40);
      target.push(0, 0.55, 0);
      target.hurtMarked = true;
    }
  }

  private static boolean breathe(ServerPlayer player) {
    BREATHS.put(player, 50);
    ModNetwork.animate(player, "power_dragon_breath", 50, true);
    return true;
  }

  static void breathTick(ServerPlayer player, int left) {
    if (left % 5 != 0) return;
    Vec3 look = player.getLookAngle();
    ServerLevel level = player.serverLevel();
    for (double far = 1; far < 8; far += 0.7) {
      Vec3 at = player
        .getEyePosition()
        .subtract(0, 0.3, 0)
        .add(look.scale(far));
      level.sendParticles(
        ModParticles.of(Realm.EMBER, "wisp"),
        at.x,
        at.y,
        at.z,
        4,
        far * 0.14,
        far * 0.1,
        far * 0.14,
        0.02
      );
    }
    play(player, SoundEvents.BLAZE_SHOOT, 0.7F);
    for (LivingEntity target : around(player, 8)) {
      Vec3 way = target
        .getEyePosition()
        .subtract(player.getEyePosition())
        .normalize();
      if (look.dot(way) < 0.75) continue;
      hurt(player, target, 4, 0);
      Realm.EMBER.strike(target, 2);
    }
  }

  private static void callTide(ServerPlayer player) {
    for (int turn = -35; turn <= 35; turn += 35) {
      Vec3 way = Vec3.directionFromRotation(0, player.getYRot() + turn);
      SpellEntity wave = SpellEntity.place(
        player.level(),
        Spell.TIDAL_WAVE,
        Realm.TIDE,
        player,
        player.position().add(way.scale(2)),
        12
      );
      wave.setYRot(player.getYRot() + turn);
    }
    player.clearFire();
  }

  private static void howl(ServerPlayer player) {
    play(player, SoundEvents.WOLF_HOWL, 0.6F);
    SpellEntity.place(
      player.level(),
      Spell.FROST_NOVA,
      Realm.FROST,
      player,
      player.position(),
      10
    );
    for (LivingEntity target : around(player, 8)) {
      target.addEffect(new MobEffectInstance(ModEffects.ROOTED, 60));
      Realm.FROST.strike(target, 2);
    }
  }

  private static void embrace(ServerPlayer player) {
    float healed = 6;
    for (LivingEntity target : around(player, 7)) {
      SpellEntity.place(
        player.level(),
        Spell.ROOT_SNARE,
        Realm.BRIAR,
        player,
        target.position(),
        7
      );
      healed += 2;
    }
    player.heal(Math.min(16, healed));
    SpellEntity.place(
      player.level(),
      Spell.HEALING_BLOOM,
      Realm.BRIAR,
      player,
      player.position(),
      0
    );
  }

  private static void judge(ServerPlayer player) {
    SpellEntity.place(
      player.level(),
      Spell.SUNBEAM,
      Realm.SUN,
      player,
      Casting.aim(player, 40),
      9
    );
    player.addEffect(new MobEffectInstance(ModEffects.SUNBLESSED, 200));
  }

  private static boolean step(ServerPlayer player) {
    ServerLevel level = player.serverLevel();
    Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
    Vec3 best = null;
    for (double far = 1; far <= 12; far += 0.5) {
      Vec3 spot = player.position().add(look.scale(far));
      for (int up = 0; up <= 1; up++) {
        Vec3 at = spot.add(0, up, 0);
        if (
          level.noCollision(
            player,
            player.getBoundingBox().move(at.subtract(player.position()))
          )
        ) {
          best = at;
          break;
        }
      }
    }
    if (best == null) return false;
    ModNetwork.animate(player, "power_void_step", 10, false);
    level.sendParticles(
      ModParticles.of(Realm.VOID, "wisp"),
      player.getX(),
      player.getY(0.5),
      player.getZ(),
      40,
      0.3,
      0.6,
      0.3,
      0.05
    );
    player.teleportTo(best.x, best.y, best.z);
    player.resetFallDistance();
    play(player, SoundEvents.ENDERMAN_TELEPORT, 0.8F);
    return true;
  }

  // ---- helpers ----

  static List<LivingEntity> around(ServerPlayer player, double range) {
    return player
      .level()
      .getEntitiesOfClass(
        LivingEntity.class,
        player.getBoundingBox().inflate(range, 3, range),
        target ->
          target != player &&
          target.isAlive() &&
          !target.isSpectator() &&
          !(target instanceof ArmorStand) &&
          !player.isAlliedTo(target) &&
          !(target instanceof OwnableEntity pet && pet.getOwner() == player) &&
          target.distanceTo(player) <= range + target.getBbWidth() / 2
      );
  }

  // Powers grow with whatever weapon you carry.
  static void hurt(
    ServerPlayer player,
    LivingEntity target,
    float amount,
    float knockback
  ) {
    float weapon = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    target.invulnerableTime = 0;
    target.hurt(
      player.damageSources().playerAttack(player),
      amount + weapon * 0.4F
    );
    if (knockback > 0) {
      target.knockback(
        knockback,
        player.getX() - target.getX(),
        player.getZ() - target.getZ()
      );
    }
  }

  static void play(ServerPlayer player, SoundEvent sound, float pitch) {
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        sound,
        SoundSource.PLAYERS,
        1.2F,
        pitch
      );
  }

  private PowerUses() {}
}
