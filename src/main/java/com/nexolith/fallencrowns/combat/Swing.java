package com.nexolith.fallencrowns.combat;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.client.SwingClient;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Swing {

  private static final int LAG_SLACK = 4;

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Active>
  > ACTIVE = ATTACHMENTS.register("swing", () ->
    AttachmentType.builder(() -> new Active()).build()
  );

  public static Move active(Player player) {
    return player.getData(ACTIVE).move;
  }

  /** How many ticks the current move has been going. */
  public static int age(Player player) {
    return player.getData(ACTIVE).age;
  }

  /** The client calls this first so it feels instant, then the server. */
  public static boolean start(Player player, Move move) {
    if (move != Move.NONE && !canStart(player, move)) return false;
    begin(player, move);
    return true;
  }

  private static boolean canStart(Player player, Move move) {
    int slack = player.level().isClientSide ? 0 : LAG_SLACK;
    return (
      age(player) + slack >= active(player).next &&
      canFight(player, move) &&
      (move.stamina == 0 || Stamina.use(player, move.stamina))
    );
  }

  private static boolean canFight(Player player, Move move) {
    return (
      isArmed(player, move) &&
      !player.isSpectator() &&
      !player.hasEffect(Stagger.STAGGERED) &&
      Dodge.active(player) == null
    );
  }

  private static boolean isArmed(Player player, Move move) {
    return move == Move.SHIELD_BASH
      ? player.getUseItem().getItem() instanceof ShieldItem
      : player.getMainHandItem().getItem() instanceof MeleeWeapon;
  }

  /** Starts a move that no click asked for, on every screen. */
  public static boolean force(ServerPlayer player, Move move) {
    if (!canFight(player, move) || active(player) == move) return false;
    begin(player, move);
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(
      player,
      new Payload(player.getId(), move)
    );
    return true;
  }

  public static void begin(Player player, Move move) {
    Active active = player.getData(ACTIVE);
    active.move = move;
    active.age = 0;
  }

  // Dodging, getting staggered or switching items cancels the move.
  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    Player player = event.getEntity();
    Active active = player.getData(ACTIVE);
    Move move = active.move;
    if (move == Move.NONE) return;

    active.age++;
    if (!canFight(player, move) || active.age > move.length) {
      begin(player, Move.NONE);
    } else if (
      player instanceof ServerPlayer attacker && move.hitsAt(active.age)
    ) {
      hitAround(attacker, move, move.isFirstHit(active.age));
    }
  }

  private static void hitAround(ServerPlayer player, Move move, boolean first) {
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        move.isHeavy() ? ModSounds.SWING_HEAVY.get() : ModSounds.SWING.get(),
        SoundSource.PLAYERS,
        1,
        Mth.randomBetween(player.getRandom(), 0.95F, 1.05F)
      );
    if (move.arc >= 100) player.sweepAttack();
    if (first) heavyEffects(player, move);
    player
      .level()
      .getEntitiesOfClass(
        LivingEntity.class,
        player.getBoundingBox().inflate(move.range),
        target -> canHit(player, target, move)
      )
      .forEach(target -> hit(player, target, move));
  }

  // Hammers shake the ground, awakened weapons throw a wave of their element.
  private static void heavyEffects(ServerPlayer player, Move move) {
    ItemStack weapon = player.getMainHandItem();
    Realm realm =
      weapon.getItem() instanceof WeaponItem item ? item.realm : null;
    Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
    if (move == Move.HAMMER_SLAM) {
      SpellEntity.show(
        Spell.SHOCKWAVE,
        realm == null ? Realm.HOLD : realm,
        player,
        player.position().add(look.scale(2))
      );
    }
    if (move.isCharged() && realm != null && WeaponItem.isAwakened(weapon)) {
      SpellEntity.shoot(
        Spell.BLADE_WAVE,
        realm,
        player,
        player.getLookAngle(),
        (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8F
      );
    }
  }

  private static boolean canHit(Player player, LivingEntity target, Move move) {
    if (
      target == player ||
      !target.isAlive() ||
      target.isSpectator() ||
      target instanceof ArmorStand ||
      player.isAlliedTo(target) ||
      (target instanceof OwnableEntity pet && pet.getOwner() == player) ||
      target.getBoundingBox().distanceToSqr(player.getEyePosition()) >
        move.range * move.range ||
      !player.hasLineOfSight(target)
    ) return false;

    Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
    Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1);
    return (
      way.length() < 1 + target.getBbWidth() / 2 ||
      look.dot(way.normalize()) >= Math.cos(Math.toRadians(move.arc / 2))
    );
  }

  private static void hit(ServerPlayer player, LivingEntity target, Move move) {
    if (!CommonHooks.onPlayerAttackTarget(player, target)) return;
    target.invulnerableTime = 0; // so every hit of a move counts
    boolean landed =
      move == Move.SHIELD_BASH
        ? bash(player, target)
        : strike(player, target, move);
    if (!landed) return;

    target.playSound(
      move == Move.SHIELD_BASH
        ? ModSounds.BLOCK.get()
        : move.isHeavy()
          ? ModSounds.HIT_HEAVY.get()
          : ModSounds.HIT.get(),
      0.9F,
      Mth.randomBetween(target.getRandom(), 0.93F, 1.07F)
    );
    Stagger.hit(target, move.poise * poise(player, move));
    if (move == Move.HAMMER_SLAM) {
      target.push(0, 0.45, 0);
      target.hurtMarked = true;
    }
    player.setLastHurtMob(target);
    player.causeFoodExhaustion(0.1F);
  }

  private static float poise(Player player, Move move) {
    return move == Move.SHIELD_BASH
      ? 1 + Heroes.of(player).rank(Skill.SHIELD_MASTER) * 0.2F
      : 1 +
          Heroes.percent(player, Skill.HEAVY_HAND) +
          Gear.percent(player, Bonus.CRUSHING);
  }

  private static boolean bash(ServerPlayer player, LivingEntity target) {
    float damage = 3 + Heroes.bonus(player, Skill.SHIELD_MASTER);
    if (!target.hurt(player.damageSources().playerAttack(player), damage)) {
      return false;
    }
    knockBack(player, target, 1);
    return true;
  }

  private static boolean strike(
    ServerPlayer player,
    LivingEntity target,
    Move move
  ) {
    ServerLevel level = player.serverLevel();
    ItemStack weapon = player.getMainHandItem();
    if (!(weapon.getItem() instanceof MeleeWeapon item)) return false;

    DamageSource source = player.damageSources().playerAttack(player);
    float base =
      (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) +
      item.bonusDamage(weapon);
    float damage = EnchantmentHelper.modifyDamage(
      level,
      weapon,
      target,
      source,
      base * move.damage
    );
    if (!target.hurt(source, damage)) return false;

    item.strike(weapon, target, move);
    float knockback = EnchantmentHelper.modifyKnockback(
      level,
      weapon,
      target,
      source,
      0
    );
    if (knockback > 0) knockBack(player, target, knockback * 0.5F);
    if (weapon.hurtEnemy(target, player)) weapon.postHurtEnemy(target, player);
    EnchantmentHelper.doPostAttackEffects(level, target, source);
    return true;
  }

  private static void knockBack(
    ServerPlayer player,
    LivingEntity target,
    float strength
  ) {
    target.knockback(
      strength,
      player.getX() - target.getX(),
      player.getZ() - target.getZ()
    );
  }

  public static void registerPayload(RegisterPayloadHandlersEvent event) {
    event
      .registrar("1")
      .playBidirectional(
        Payload.TYPE,
        Payload.CODEC,
        new DirectionalPayloadHandler<>(
          (payload, context) -> SwingClient.show(payload),
          Swing::onRequest
        )
      );
  }

  private static void onRequest(Payload payload, IPayloadContext context) {
    Player player = context.player();
    if (!start(player, payload.move())) return;
    PacketDistributor.sendToPlayersTrackingEntity(
      player,
      new Payload(player.getId(), payload.move())
    );
  }

  public record Payload(
    int playerId,
    Move move
  ) implements CustomPacketPayload {
    static final Type<Payload> TYPE = new Type<>(FallenCrowns.id("swing"));

    static final StreamCodec<FriendlyByteBuf, Payload> CODEC =
      StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        Payload::playerId,
        NeoForgeStreamCodecs.enumCodec(Move.class),
        Payload::move,
        Payload::new
      );

    @Override
    public Type<Payload> type() {
      return TYPE;
    }
  }

  private static final class Active {

    private Move move = Move.NONE;
    private int age;
  }

  private Swing() {}
}
