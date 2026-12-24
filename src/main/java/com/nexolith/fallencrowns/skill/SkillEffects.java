package com.nexolith.fallencrowns.skill;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.combat.Stamina;
import com.nexolith.fallencrowns.combat.Swing;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.item.WeaponType;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Bestiary;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the passive skills do. The arts at the end of each path are Powers. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class SkillEffects {

  private static final float WEAK = 1 / 3F;
  private static final float CRITICAL = 1.5F;
  private static final float OVERLOAD = 0.8F;
  private static final float BIG_HEALTH = 150; // champions and bosses
  private static final int SURE_HIT_TICKS = 60;
  private static final int MARK_TICKS = 100;
  private static final int CALM_TICKS = 160;
  private static final int REGROWTH_TICKS = 80;
  private static final int UNBROKEN_COOLDOWN = 6000;
  private static final int UNBROKEN_HEALTH = 6;

  /** Until when the next hit of a player is critical for sure. */
  private static final Map<ServerPlayer, Long> SURE_HITS = new WeakHashMap<>();

  private static final Map<ServerPlayer, Long> LAST_FIGHTS =
    new WeakHashMap<>();
  private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();
  private static final Map<UUID, Long> UNBROKEN_AGAIN =
    new ConcurrentHashMap<>();

  private static boolean twin; // the second arrow doesn't get a third one

  private record Mark(float bonus, long until) {}

  private static float percent(Player player, Skill skill) {
    return Heroes.percent(player, skill);
  }

  public static boolean isLucky(Player player, Skill skill) {
    return player.getRandom().nextFloat() < percent(player, skill);
  }

  // ---- damage ----

  @SubscribeEvent(priority = EventPriority.LOW)
  static void onDamage(LivingIncomingDamageEvent event) {
    DamageSource source = event.getSource();
    LivingEntity target = event.getEntity();
    if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

    float amount = event.getAmount() * (1 + marked(target));
    if (source.getEntity() instanceof ServerPlayer player && player != target) {
      LAST_FIGHTS.put(player, now(player));
      amount *= attack(player, target, source);
    }
    if (target instanceof ServerPlayer player) {
      LAST_FIGHTS.put(player, now(player));
      amount *= 1 - percent(player, Skill.IRON_SKIN);
      amount *= 1 - Gear.percent(player, Bonus.WARD);
      if (isMagic(source)) amount *= 1 - percent(player, Skill.WARDING);
    }
    if (ownerOf(source.getEntity()) instanceof Player owner) {
      amount *= 1 + percent(owner, Skill.PACK_LEADER);
    }
    if (ownerOf(target) instanceof Player owner) {
      amount *= 1 - percent(owner, Skill.PACK_LEADER);
    }
    event.setAmount(amount);
  }

  private static float attack(
    ServerPlayer player,
    LivingEntity target,
    DamageSource source
  ) {
    Entity direct = source.getDirectEntity();
    float bonus = Gear.percent(player, Bonus.MIGHT);
    if (target.getMaxHealth() >= BIG_HEALTH) {
      bonus += Gear.percent(player, Bonus.SLAYING);
    }
    if (direct == player) {
      bonus += percent(player, Skill.SHARP_EDGE);
      if (Swing.active(player).isCharged()) {
        bonus += percent(player, Skill.FOLLOW_THROUGH);
      }
      if (
        player.getMainHandItem().getItem() instanceof WeaponItem weapon &&
        weapon.type == WeaponType.DAGGER
      ) bonus += percent(player, Skill.DAGGER_DANCE);
      if (isBehind(player, target)) bonus += percent(player, Skill.BACKSTAB);
    } else if (direct instanceof AbstractArrow arrow) {
      bonus += percent(player, Skill.STEADY_AIM);
      if (arrow.getY() > target.getEyeY() - target.getBbHeight() * 0.12) {
        bonus += percent(player, Skill.HEADHUNTER);
      }
      float far = Mth.clamp((player.distanceTo(target) - 10) / 30, 0, 1);
      bonus += far * percent(player, Skill.LONG_SHOT);
      mark(player, target);
    } else if (direct instanceof SpellEntity) {
      bonus += percent(player, Skill.SPELL_POWER);
      bonus += Gear.percent(player, Bonus.MAGIC);
    }
    if (target.hasEffect(Stagger.STAGGERED)) {
      bonus += percent(player, Skill.BREAKER);
    }
    bonus += Bestiary.bonus(player, target.getType());
    if (isWeak(target)) bonus += percent(player, Skill.EXECUTIONER);
    if (isWeak(player)) bonus += percent(player, Skill.LAST_STAND);
    if (!isCritical(player, target)) return 1 + bonus;
    return (1 + bonus) * (CRITICAL + Gear.percent(player, Bonus.CRUELTY));
  }

  private static boolean isWeak(LivingEntity entity) {
    return entity.getHealth() < entity.getMaxHealth() * WEAK;
  }

  private static boolean isBehind(Entity attacker, LivingEntity target) {
    Vec3 way = target
      .position()
      .subtract(attacker.position())
      .multiply(1, 0, 1)
      .normalize();
    return Vec3.directionFromRotation(0, target.yBodyRot).dot(way) > 0.5;
  }

  private static boolean isMagic(DamageSource source) {
    return (
      source.getDirectEntity() instanceof SpellEntity ||
      source.is(Tags.DamageTypes.IS_MAGIC)
    );
  }

  private static LivingEntity ownerOf(Entity entity) {
    return entity instanceof OwnableEntity pet ? pet.getOwner() : null;
  }

  private static boolean isCritical(ServerPlayer player, LivingEntity target) {
    Long sure = SURE_HITS.remove(player);
    float chance =
      percent(player, Skill.KEEN_EYE) + Gear.percent(player, Bonus.PRECISION);
    if (
      (sure == null || sure < now(player)) &&
      player.getRandom().nextFloat() >= chance
    ) return false;

    player.crit(target);
    play(target, ModSounds.CRIT.get(), 1);
    int bleeding = Heroes.bonus(player, Skill.DEEP_CUTS);
    if (bleeding > 0) {
      target.addEffect(
        new MobEffectInstance(ModEffects.BLEEDING, bleeding * 20),
        player
      );
    }
    return true;
  }

  /** The next hit within three seconds is critical. */
  public static void sureHit(ServerPlayer player) {
    SURE_HITS.put(player, now(player) + SURE_HIT_TICKS);
  }

  private static void mark(ServerPlayer player, LivingEntity target) {
    float bonus = percent(player, Skill.MARKED_PREY);
    if (bonus == 0) return;
    MARKS.put(target, new Mark(bonus, now(target) + MARK_TICKS));
    target.addEffect(
      new MobEffectInstance(MobEffects.GLOWING, MARK_TICKS, 0, false, false)
    );
  }

  private static float marked(LivingEntity target) {
    Mark mark = MARKS.get(target);
    return mark == null || mark.until() < now(target) ? 0 : mark.bonus();
  }

  @SubscribeEvent
  static void onDamaged(LivingDamageEvent.Post event) {
    if (event.getNewDamage() <= 0) return;
    DamageSource source = event.getSource();
    if (
      source.getEntity() instanceof ServerPlayer player &&
      player != event.getEntity()
    ) {
      if (source.getDirectEntity() == player) {
        Stamina.give(player, Heroes.bonus(player, Skill.BATTLE_RHYTHM));
      }
      float leech = Gear.percent(player, Bonus.LEECH);
      if (leech > 0) player.heal(event.getNewDamage() * leech);
    }
    if (
      event.getEntity() instanceof ServerPlayer player &&
      source.getDirectEntity() instanceof LivingEntity attacker &&
      !source.is(DamageTypes.THORNS)
    ) {
      int thorns = Gear.bonus(player, Bonus.THORNS);
      if (thorns > 0) {
        attacker.hurt(player.damageSources().thorns(player), thorns);
      }
    }
  }

  @SubscribeEvent
  static void onKill(LivingDeathEvent event) {
    if (
      !(event.getSource().getEntity() instanceof ServerPlayer player) ||
      player == event.getEntity()
    ) return;
    int healed = Heroes.bonus(player, Skill.BLOODLUST);
    if (event.getSource().getDirectEntity() instanceof SpellEntity) {
      healed += Heroes.bonus(player, Skill.SIPHON);
    }
    if (healed > 0) player.heal(healed);
  }

  // ---- staying alive ----

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  static void onDeath(LivingDeathEvent event) {
    if (
      !(event.getEntity() instanceof ServerPlayer player) ||
      !Heroes.has(player, Skill.UNBROKEN) ||
      event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
    ) return;
    long wait = UNBROKEN_AGAIN.getOrDefault(player.getUUID(), 0L) - now(player);
    // Another world can be much younger, so only believe short waits.
    if (wait > 0 && wait <= UNBROKEN_COOLDOWN) return;

    event.setCanceled(true);
    UNBROKEN_AGAIN.put(player.getUUID(), now(player) + UNBROKEN_COOLDOWN);
    player.setHealth(UNBROKEN_HEALTH);
    player.addEffect(
      new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4)
    );
    player.clearFire();
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.unbroken").withColor(
        Path.GUARDIAN.color
      ),
      true
    );
    play(player, SoundEvents.TOTEM_USE, 1.2F);
    player
      .serverLevel()
      .sendParticles(
        ParticleTypes.TOTEM_OF_UNDYING,
        player.getX(),
        player.getY(0.5),
        player.getZ(),
        60,
        0.4,
        0.7,
        0.4,
        0.3
      );
  }

  @SubscribeEvent
  static void onHeal(LivingHealEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      event.setAmount(
        event.getAmount() *
          (1 +
            percent(player, Skill.RENEWAL) +
            Gear.percent(player, Bonus.HEALING))
      );
    }
  }

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (
      event.getEntity() instanceof ServerPlayer player &&
      player.tickCount % REGROWTH_TICKS == 0 &&
      now(player) - LAST_FIGHTS.getOrDefault(player, 0L) > CALM_TICKS
    ) {
      int healed = Heroes.bonus(player, Skill.REGROWTH);
      if (healed > 0) player.heal(healed);
    }
  }

  @SubscribeEvent
  static void onSeen(LivingVisibilityEvent event) {
    if (event.getEntity() instanceof Player player) {
      event.modifyVisibility(1 - percent(player, Skill.SOFT_STEPS));
    }
  }

  /** How long a staff or tome needs after a spell. */
  public static int recharge(Player player, int ticks) {
    float faster =
      percent(player, Skill.QUICK_MIND) + Gear.percent(player, Bonus.FOCUS);
    if (player.hasEffect(ModEffects.OVERLOAD)) faster = OVERLOAD;
    return Math.round(ticks * (1 - Math.min(faster, OVERLOAD)));
  }

  /** The player dodged right through a hit. */
  public static void onDodged(ServerPlayer player) {
    int stamina = Heroes.bonus(player, Skill.COUNTER);
    if (stamina == 0) return;
    Stamina.give(player, stamina);
    sureHit(player);
    play(player, ModSounds.DODGE.get(), 1.3F);
  }

  // ---- bows ----

  // Runs on both sides, so the bow in your hand bends faster too.
  @SubscribeEvent
  static void onDraw(LivingEntityUseItemEvent.Tick event) {
    if (
      !(event.getEntity() instanceof Player player) ||
      !(event.getItem().getItem() instanceof BowItem)
    ) return;
    float faster = percent(player, Skill.QUICK_DRAW);
    if ((player.tickCount * faster) % 1 < faster) {
      event.setDuration(event.getDuration() - 1);
    }
  }

  @SubscribeEvent
  static void onShot(EntityJoinLevelEvent event) {
    if (
      twin ||
      event.loadedFromDisk() ||
      !(event.getEntity() instanceof AbstractArrow arrow) ||
      !(arrow.getOwner() instanceof ServerPlayer player) ||
      arrow.tickCount > 0
    ) return;
    if (arrow.pickup == Pickup.ALLOWED && isLucky(player, Skill.FLETCHER)) {
      arrow.pickup = Pickup.CREATIVE_ONLY;
      player.getInventory().add(arrow.getPickupItemStackOrigin().copy());
    }
    if (arrow.getWeaponItem() != null && isLucky(player, Skill.TWIN_SHOT)) {
      shootTwin(player, arrow);
    }
  }

  private static void shootTwin(ServerPlayer player, AbstractArrow arrow) {
    CompoundTag tag = arrow.saveWithoutId(new CompoundTag());
    tag.remove("UUID");
    if (
      !(arrow.getType().create(player.level()) instanceof AbstractArrow copy)
    ) return;
    copy.load(tag);
    copy.setOwner(player);
    copy.pickup = Pickup.CREATIVE_ONLY;
    copy.setDeltaMovement(arrow.getDeltaMovement().yRot(0.06F));
    twin = true;
    player.level().addFreshEntity(copy);
    twin = false;
  }

  // ---- food and loot ----

  @SubscribeEvent
  static void onMeal(LivingEntityUseItemEvent.Finish event) {
    if (
      event.getEntity() instanceof ServerPlayer player &&
      event.getItem().getFoodProperties(player) != null
    ) {
      player.getFoodData().eat(Heroes.bonus(player, Skill.HEARTY_EATER), 0.4F);
    }
  }

  @SubscribeEvent
  static void onOre(BlockDropsEvent event) {
    if (
      event.getBreaker() instanceof ServerPlayer player &&
      event.getState().is(Tags.Blocks.ORES) &&
      !event.getDrops().isEmpty() &&
      isLucky(player, Skill.PROSPECTOR)
    ) {
      ItemEntity drop = event.getDrops().getFirst();
      // Silk touch doesn't make more ore blocks.
      if (!drop.getItem().is(event.getState().getBlock().asItem())) {
        event.getDrops().add(copy(drop, 1));
      }
    }
  }

  @SubscribeEvent
  static void onDrops(LivingDropsEvent event) {
    if (
      !(event.getEntity() instanceof Enemy) ||
      !(event.getEntity().getKillCredit() instanceof ServerPlayer player)
    ) return;
    List<ItemEntity> drops = event
      .getDrops()
      .stream()
      .filter(drop -> drop.getItem().isStackable())
      .toList();
    if (drops.isEmpty() || !isLucky(player, Skill.SCAVENGER)) return;
    ItemEntity drop = drops.get(player.getRandom().nextInt(drops.size()));
    event.getDrops().add(copy(drop, drop.getItem().getCount()));
  }

  private static ItemEntity copy(ItemEntity drop, int count) {
    ItemStack stack = drop.getItem().copyWithCount(count);
    ItemEntity more = new ItemEntity(
      drop.level(),
      drop.getX(),
      drop.getY(),
      drop.getZ(),
      stack
    );
    more.setDefaultPickUpDelay();
    return more;
  }

  // ---- helpers ----

  private static long now(LivingEntity entity) {
    return entity.level().getGameTime();
  }

  private static void play(LivingEntity at, SoundEvent sound, float pitch) {
    if (!(at.level() instanceof ServerLevel level)) return;
    level.playSound(
      null,
      at.blockPosition(),
      sound,
      SoundSource.PLAYERS,
      1,
      pitch
    );
  }

  private SkillEffects() {}
}
