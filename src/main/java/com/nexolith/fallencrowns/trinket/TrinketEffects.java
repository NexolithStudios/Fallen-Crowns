package com.nexolith.fallencrowns.trinket;

import static com.nexolith.fallencrowns.trinket.Trinkets.wears;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.skill.Heroes;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the amulets and cloaks with a line of their own do. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class TrinketEffects {

  private static final int OATH_COOLDOWN = 1200;
  private static final int HITS_PER_LIGHTNING = 6;
  private static final int HASTE_PER_KILL = 40;

  private static final Set<Trinket> SPECIAL = EnumSet.of(
    Trinket.HOLD_AMULET,
    Trinket.EMBER_AMULET,
    Trinket.TIDE_AMULET,
    Trinket.FROST_AMULET,
    Trinket.BRIAR_AMULET,
    Trinket.SUN_AMULET,
    Trinket.STORM_AMULET,
    Trinket.VOID_AMULET,
    Trinket.HOLD_CLOAK,
    Trinket.EMBER_CLOAK,
    Trinket.TIDE_CLOAK,
    Trinket.FROST_CLOAK,
    Trinket.BRIAR_CLOAK,
    Trinket.SUN_CLOAK,
    Trinket.STORM_CLOAK,
    Trinket.VOID_CLOAK
  );

  private static final Map<ServerPlayer, Long> OATHS = new WeakHashMap<>();
  private static final Map<ServerPlayer, Integer> HITS = new WeakHashMap<>();

  /** True if its tooltip needs more than the bonuses. */
  static boolean isSpecial(Trinket trinket) {
    return SPECIAL.contains(trinket);
  }

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (
      !(event.getEntity() instanceof ServerPlayer player) ||
      player.tickCount % 20 != 0
    ) return;
    if (wears(player, Trinket.EMBER_CLOAK)) {
      give(player, MobEffects.FIRE_RESISTANCE, 60);
    }
    if (wears(player, Trinket.TIDE_CLOAK) && player.isInWater()) {
      give(player, MobEffects.DOLPHINS_GRACE, 60);
    }
    if (wears(player, Trinket.TIDE_AMULET)) {
      give(player, MobEffects.WATER_BREATHING, 60);
      if (player.isInWaterRainOrBubble()) player.heal(0.5F);
    }
    if (wears(player, Trinket.FROST_CLOAK)) {
      player.setTicksFrozen(0);
      player.removeEffect(ModEffects.FROSTBITE);
    }
    if (
      wears(player, Trinket.BRIAR_AMULET) && player.tickCount % 80 == 0
    ) player.heal(1);
  }

  private static void give(
    ServerPlayer player,
    Holder<MobEffect> effect,
    int ticks
  ) {
    player.addEffect(
      new MobEffectInstance(effect, ticks, 0, true, false, false)
    );
  }

  @SubscribeEvent(priority = EventPriority.LOW)
  static void onDamage(LivingIncomingDamageEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    DamageSource source = event.getSource();
    if (
      wears(player, Trinket.SUN_CLOAK) &&
      (source.getDirectEntity() instanceof AbstractArrow ||
        source.getDirectEntity() instanceof SpellEntity)
    ) event.setAmount(event.getAmount() * 0.75F);
  }

  @SubscribeEvent
  static void onDamaged(LivingDamageEvent.Post event) {
    if (event.getNewDamage() <= 0) return;
    DamageSource source = event.getSource();
    if (
      event.getEntity() instanceof ServerPlayer player &&
      source.getEntity() instanceof LivingEntity attacker &&
      attacker != player
    ) strikeBack(player, attacker, source.getDirectEntity() == attacker);
    if (
      source.getEntity() instanceof ServerPlayer player &&
      player != event.getEntity() &&
      wears(player, Trinket.STORM_AMULET) &&
      HITS.merge(player, 1, Integer::sum) >= HITS_PER_LIGHTNING
    ) {
      HITS.put(player, 0);
      callLightning(player, event.getEntity());
    }
  }

  private static void strikeBack(
    ServerPlayer player,
    LivingEntity attacker,
    boolean close
  ) {
    if (close && wears(player, Trinket.EMBER_AMULET)) {
      attacker.igniteForSeconds(5);
    }
    if (
      close &&
      wears(player, Trinket.FROST_AMULET) &&
      player.getRandom().nextInt(3) == 0
    ) {
      attacker.addEffect(new MobEffectInstance(ModEffects.ROOTED, 30));
      Realm.FROST.strike(attacker, 1);
    }
    long now = player.level().getGameTime();
    Long next = OATHS.get(player);
    if (
      wears(player, Trinket.HOLD_AMULET) &&
      player.getHealth() < player.getMaxHealth() / 3 &&
      (next == null || now >= next)
    ) {
      OATHS.put(player, now + OATH_COOLDOWN);
      player.addEffect(
        new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2)
      );
      player
        .level()
        .playSound(
          null,
          player.blockPosition(),
          SoundEvents.BELL_BLOCK,
          SoundSource.PLAYERS,
          1,
          0.8F
        );
    }
  }

  private static void callLightning(ServerPlayer player, LivingEntity target) {
    ServerLevel level = player.serverLevel();
    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
    if (bolt != null) {
      bolt.moveTo(target.position());
      bolt.setVisualOnly(true);
      level.addFreshEntity(bolt);
    }
    target.invulnerableTime = 0;
    target.hurt(
      player.damageSources().indirectMagic(player, player),
      6 + Heroes.of(player).level() * 0.2F
    );
    Realm.STORM.strike(target, 1);
  }

  @SubscribeEvent
  static void onKill(LivingDeathEvent event) {
    if (
      !(event.getSource().getEntity() instanceof ServerPlayer player) ||
      player == event.getEntity()
    ) return;
    if (wears(player, Trinket.SUN_AMULET)) {
      player.addEffect(new MobEffectInstance(ModEffects.SUNBLESSED, 160));
    }
    if (wears(player, Trinket.VOID_AMULET)) {
      Powers.hasten(player, HASTE_PER_KILL);
    }
  }

  @SubscribeEvent
  static void onSeen(LivingVisibilityEvent event) {
    if (
      event.getEntity() instanceof Player player &&
      player.isShiftKeyDown() &&
      wears(player, Trinket.BRIAR_CLOAK)
    ) event.modifyVisibility(0.3);
  }

  // Holding jump glides, see TrinketClient. Landing never hurts either way.
  @SubscribeEvent
  static void onFall(LivingFallEvent event) {
    if (
      event.getEntity() instanceof Player player &&
      wears(player, Trinket.STORM_CLOAK)
    ) event.setCanceled(true);
  }

  /** The player started to dodge. */
  public static void onDodge(ServerPlayer player) {
    if (wears(player, Trinket.VOID_CLOAK)) {
      player.addEffect(
        new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, true, false)
      );
    }
  }

  private TrinketEffects() {}
}
