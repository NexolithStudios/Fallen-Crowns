package com.nexolith.fallencrowns.magic;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Dodge;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.net.ModNetwork;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Starts a player animation and lets the magic happen on the right frame. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Casting {

  private static final Map<ServerPlayer, Cast> CASTS = new WeakHashMap<>();

  public static boolean begin(
    ServerPlayer player,
    String animation,
    int length,
    int castTick,
    Consumer<ServerPlayer> effect
  ) {
    if (
      CASTS.containsKey(player) ||
      player.hasEffect(Stagger.STAGGERED) ||
      Dodge.active(player) != null
    ) return false;
    CASTS.put(player, new Cast(player.tickCount + castTick, effect));
    ModNetwork.animate(player, animation, length, true);
    return true;
  }

  // Dying, getting staggered or dodging breaks the spell.
  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    Cast cast = CASTS.get(player);
    if (cast == null) return;
    if (
      !player.isAlive() ||
      player.hasEffect(Stagger.STAGGERED) ||
      Dodge.active(player) != null
    ) {
      CASTS.remove(player);
    } else if (player.tickCount >= cast.tick()) {
      CASTS.remove(player);
      cast.effect().accept(player);
    }
  }

  /** Where the player is looking, on the ground. */
  public static Vec3 aim(ServerPlayer player, double range) {
    Vec3 eyes = player.getEyePosition();
    Vec3 end = player.pick(range, 1, false).getLocation();
    EntityHitResult hit = ProjectileUtil.getEntityHitResult(
      player,
      eyes,
      end,
      player.getBoundingBox().expandTowards(end.subtract(eyes)).inflate(1),
      target -> target instanceof LivingEntity && !target.isSpectator(),
      range * range
    );
    Vec3 at = hit == null ? end : hit.getEntity().position();
    return SpellEntity.ground(player.level(), at.add(0, 0.6, 0));
  }

  /** Casts one of the big spells from a tome. */
  public static void cast(ServerPlayer player, Spell spell, float power) {
    float damage = spell.damage * power;
    Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
    switch (spell.kind) {
      case BULWARK, BLOOM -> SpellEntity.place(
        player.level(),
        spell,
        spell.realm,
        player,
        player.position(),
        damage
      );
      case WAVE -> SpellEntity.place(
        player.level(),
        spell,
        spell.realm,
        player,
        player.position().add(look.scale(1.5)),
        damage
      );
      case RIFT -> SpellEntity.openRift(
        player,
        player.position().add(look.scale(2)),
        aim(player, 32)
      );
      default -> SpellEntity.place(
        player.level(),
        spell,
        spell.realm,
        player,
        aim(player, 28),
        damage
      );
    }
  }

  private record Cast(int tick, Consumer<ServerPlayer> effect) {}

  private Casting() {}
}
