package com.nexolith.fallencrowns.power;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.Move;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.combat.Swing;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.RealmArrow;
import com.nexolith.fallencrowns.entity.SpiritWolf;
import com.nexolith.fallencrowns.item.RealmBowItem;
import com.nexolith.fallencrowns.item.StaffItem;
import com.nexolith.fallencrowns.item.TomeItem;
import com.nexolith.fallencrowns.magic.Casting;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.SkillEffects;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** What the six arts at the end of the skill paths do. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
final class Arts {

  private static final int GUARD_TICKS = 200;
  private static final int RAIN_TICKS = 44;
  private static final double RAIN_RADIUS = 3.4;
  private static final double RAIN_HEIGHT = 15;
  private static final double STEP_RANGE = 18;
  private static final int OVERLOAD_TICKS = 160;

  /** Players whose arrows are still coming down, and where. */
  private static final Map<ServerPlayer, Rain> RAINS = new WeakHashMap<>();

  private record Rain(Vec3 at, int until) {}

  static boolean use(ServerPlayer player, Power art) {
    return switch (art) {
      case WHIRLWIND -> whirl(player);
      case BULWARK -> Casting.begin(player, "art_bulwark", 30, 11, Arts::guard);
      case ARROW_RAIN -> Casting.begin(
        player,
        "art_arrow_rain",
        28,
        16,
        Arts::rain
      );
      case SHADOWSTEP -> step(player);
      case OVERLOAD -> Casting.begin(
        player,
        "art_overload",
        28,
        12,
        Arts::overload
      );
      case BEAST_CALL -> Casting.begin(
        player,
        "art_beast_call",
        36,
        13,
        Arts::callBeasts
      );
      default -> false;
    };
  }

  private static boolean whirl(ServerPlayer player) {
    if (Swing.force(player, Move.WHIRLWIND)) return true;
    tell(player, "needs_weapon");
    return false;
  }

  /** Shields for you and everyone near you, and room to breathe. */
  private static void guard(ServerPlayer player) {
    SpellEntity.place(
      player.level(),
      Spell.ROYAL_BULWARK,
      Realm.HOLD,
      player,
      player.position(),
      0
    );
    SpellEntity.show(Spell.SHOCKWAVE, Realm.HOLD, player, player.position());
    PowerUses.play(player, ModSounds.hit(Realm.HOLD), 0.9F);
    for (LivingEntity friend : player
      .level()
      .getEntitiesOfClass(
        LivingEntity.class,
        player.getBoundingBox().inflate(8, 3, 8),
        friend -> isFriend(player, friend)
      )) {
      friend.addEffect(
        new MobEffectInstance(MobEffects.ABSORPTION, GUARD_TICKS, 1)
      );
      friend.addEffect(
        new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, GUARD_TICKS)
      );
    }
    for (LivingEntity target : PowerUses.around(player, 4.5)) {
      Stagger.hit(target, 20);
      target.knockback(
        1.3,
        player.getX() - target.getX(),
        player.getZ() - target.getZ()
      );
      target.hurtMarked = true;
    }
  }

  private static boolean isFriend(ServerPlayer player, LivingEntity other) {
    return (
      other instanceof Player ||
      (other instanceof OwnableEntity pet && pet.getOwner() == player)
    );
  }

  private static void rain(ServerPlayer player) {
    PowerUses.play(player, ModSounds.BOW.get(), 0.7F);
    RAINS.put(
      player,
      new Rain(Casting.aim(player, 36), player.tickCount + RAIN_TICKS)
    );
  }

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    Rain rain = RAINS.get(player);
    if (rain == null) return;
    if (player.tickCount > rain.until() || !player.isAlive()) {
      RAINS.remove(player);
      return;
    }
    dropArrow(player, rain.at());
  }

  private static void dropArrow(ServerPlayer player, Vec3 center) {
    RandomSource random = player.getRandom();
    double turn = random.nextDouble() * Math.PI * 2;
    double far = random.nextDouble() * RAIN_RADIUS; // denser in the middle
    Vec3 ground = center.add(Math.cos(turn) * far, 0.5, Math.sin(turn) * far);
    // Inside a castle they start right below the ceiling.
    Vec3 sky = player
      .level()
      .clip(
        new ClipContext(
          ground,
          ground.add(0, RAIN_HEIGHT, 0),
          ClipContext.Block.COLLIDER,
          ClipContext.Fluid.NONE,
          player
        )
      )
      .getLocation();
    Realm realm =
      player.getMainHandItem().getItem() instanceof RealmBowItem bow
        ? bow.realm
        : null;
    RealmArrow arrow = RealmArrow.rain(player, realm);
    arrow.setPos(sky.subtract(0, 0.6, 0));
    arrow.setBaseDamage(2 + Heroes.of(player).level() * 0.05);
    arrow.shoot(random.nextGaussian() * 0.04, -1, 0, 1.9F, 0);
    player.level().addFreshEntity(arrow);
  }

  /** Behind the enemy you look at. The next hit is a critical one. */
  private static boolean step(ServerPlayer player) {
    LivingEntity target = target(player);
    Vec3 spot = target == null ? null : spotBehind(player, target);
    if (spot == null) {
      tell(player, "needs_target");
      return false;
    }
    smoke(player);
    player.teleportTo(spot.x, spot.y, spot.z);
    player.lookAt(Anchor.EYES, target.getEyePosition());
    player.resetFallDistance();
    smoke(player);
    ModNetwork.animate(player, "art_shadowstep", 12, true);
    PowerUses.play(player, ModSounds.cast(Realm.VOID), 1.4F);
    SkillEffects.sureHit(player);
    return true;
  }

  @Nullable
  private static LivingEntity target(ServerPlayer player) {
    Vec3 eyes = player.getEyePosition();
    Vec3 end = player.pick(STEP_RANGE, 1, false).getLocation();
    EntityHitResult hit = ProjectileUtil.getEntityHitResult(
      player,
      eyes,
      end,
      player.getBoundingBox().expandTowards(end.subtract(eyes)).inflate(1.5),
      target -> target instanceof LivingEntity && target.isPickable(),
      STEP_RANGE * STEP_RANGE
    );
    return hit != null && hit.getEntity() instanceof LivingEntity target
      ? target
      : null;
  }

  // Right behind it, or as close to that as there is room.
  @Nullable
  private static Vec3 spotBehind(ServerPlayer player, LivingEntity target) {
    double far = target.getBbWidth() / 2 + 1;
    for (int turn : new int[] { 180, 140, 220, 90, 270, 40, 320 }) {
      Vec3 way = Vec3.directionFromRotation(0, target.yBodyRot + turn);
      for (int up = 0; up <= 1; up++) {
        Vec3 spot = target.position().add(way.scale(far)).add(0, up, 0);
        if (
          player
            .level()
            .noCollision(
              player,
              player.getBoundingBox().move(spot.subtract(player.position()))
            )
        ) return spot;
      }
    }
    return null;
  }

  private static void smoke(ServerPlayer player) {
    player
      .serverLevel()
      .sendParticles(
        ModParticles.of(Realm.VOID, "wisp"),
        player.getX(),
        player.getY(0.5),
        player.getZ(),
        30,
        0.3,
        0.6,
        0.3,
        0.04
      );
  }

  private static void overload(ServerPlayer player) {
    Item held = player.getMainHandItem().getItem();
    Realm realm = switch (held) {
      case StaffItem staff -> staff.realm;
      case TomeItem tome -> tome.realm;
      default -> Realm.STORM;
    };
    SpellEntity.show(Spell.MAGIC_CIRCLE, realm, player, player.position());
    PowerUses.play(player, ModSounds.ALTAR_DONE.get(), 1.3F);
    player.addEffect(
      new MobEffectInstance(ModEffects.OVERLOAD, OVERLOAD_TICKS)
    );
    player.getCooldowns().removeCooldown(held);
  }

  private static void callBeasts(ServerPlayer player) {
    PowerUses.play(player, ModSounds.HOWL.get(), 1);
    SpiritWolf.call(player);
  }

  private static void tell(ServerPlayer player, String message) {
    player.displayClientMessage(
      Component.translatable("message.fallencrowns." + message),
      true
    );
  }

  private Arts() {}
}
