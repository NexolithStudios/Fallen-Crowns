package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.net.EruptionPayload;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.world.age.WorldAge;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The last boss. He calls the eight realms back, one after the other: their
 * floor burns, their magic falls from the sky, and the ghost of the king who
 * held them fights at his side.
 */
public class FirstKing extends RealmMob {

  private static final int NOBODY = -1;

  /** How long one realm answers him, and the rest before the next one. */
  private static final int CALL_TICKS = 260;
  private static final int REST_TICKS = 140;
  private static final int ANGRY_REST_TICKS = 30;

  /** From the circle on the ground to what comes out of it. */
  private static final int OMEN_TICKS = 22;

  private static final float SLICE = 45;
  private static final double HEALTH_PER_HERO = 0.6;
  private static final ResourceLocation MANY_HEROES = FallenCrowns.id(
    "many_heroes"
  );

  private static final EntityDataAccessor<Integer> CALLED =
    SynchedEntityData.defineId(FirstKing.class, EntityDataSerializers.INT);

  private record Omen(Vec3 at, Realm realm, int tick) {}

  private final List<Eruption> eruptions = new ArrayList<>();
  private final List<Omen> omens = new ArrayList<>();
  private int next;
  private int callEnds;
  private int nextCall;
  private boolean fighting;
  private boolean gone;

  public FirstKing(EntityType<? extends RealmMob> type, Level level) {
    super(type, level);
    xpReward = 3000;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(CALLED, NOBODY);
  }

  /** The realm that answers him right now. */
  @Nullable
  public Realm called() {
    int called = entityData.get(CALLED);
    return called == NOBODY ? null : Realm.byIndex(called);
  }

  // Everything he does belongs to the realm he called.
  @Override
  public Realm realm() {
    Realm called = called();
    return called == null ? super.realm() : called;
  }

  /** The middle of the crown. Anywhere else it is where he stands. */
  private Vec3 arena() {
    return Crownfall.isHere(level()) ? Crownfall.CENTER : position();
  }

  // ---- the fight ----

  @Override
  public void aiStep() {
    super.aiStep();
    if (
      !(level() instanceof ServerLevel level) ||
      isDeadOrDying() ||
      isDormant() ||
      isActing()
    ) return;
    if (!fighting) begin(level);
    if (Crownfall.isHere(level) && getY() < Crownfall.CENTER.y - 10) {
      Crownfall.pullBack(this);
    }

    eruptions.removeIf(eruption -> eruption.tick(this));
    omens.removeIf(omen -> fulfill(level, omen));
    if (called() == null) return;
    if (tickCount >= callEnds) {
      entityData.set(CALLED, NOBODY);
    } else if (tickCount % (isEnraged() ? 32 : 48) == 0) {
      heroes().forEach(this::foretell);
    }
  }

  // The more heroes come, the longer he lasts.
  private void begin(ServerLevel level) {
    fighting = true;
    nextCall = tickCount + 100;
    int others = heroes().size() - 1;
    AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
    if (others <= 0 || health.hasModifier(MANY_HEROES)) return;
    health.addPermanentModifier(
      new AttributeModifier(
        MANY_HEROES,
        others * HEALTH_PER_HERO,
        Operation.ADD_MULTIPLIED_BASE
      )
    );
    setHealth(getMaxHealth());
  }

  private List<Player> heroes() {
    return level().getEntitiesOfClass(
      Player.class,
      getBoundingBox().inflate(60, 24, 60),
      player ->
        player.isAlive() && !player.isCreative() && !player.isSpectator()
    );
  }

  @Override
  boolean tryAttack(LivingEntity target) {
    if (tickCount < nextCall) return super.tryAttack(target);
    begin(MobKinds.CALL_REALM);
    return true;
  }

  /** The next realm answers. */
  void call() {
    Realm realm = Realm.byIndex(next++ % Realm.values().length);
    entityData.set(CALLED, realm.ordinal());
    callEnds = tickCount + CALL_TICKS;
    nextCall = callEnds + (isEnraged() ? ANGRY_REST_TICKS : REST_TICKS);
    playSound(ModSounds.LIGHT.get(), 3, ModSounds.note(realm.ordinal()));
    playSound(ModSounds.cast(realm), 3, 0.8F);

    int own = realm.ordinal();
    if (isEnraged()) {
      // Every other slice, and then the ones that were safe.
      for (int i = 0; i < 8; i++) erupt(realm, own + i, i % 2 == 0 ? 44 : 92);
    } else {
      erupt(realm, own, 44);
      erupt(realm, own + 2 + random.nextInt(5), 80);
    }
    if (getTarget() != null) echo(realm, getTarget());
  }

  private void erupt(Realm realm, int slice, int warning) {
    Eruption eruption = new Eruption(
      arena(),
      realm,
      (slice % 8) * SLICE,
      SLICE,
      (float) Crownfall.RADIUS,
      warning
    );
    eruptions.add(eruption);
    PacketDistributor.sendToPlayersTrackingEntity(
      this,
      new EruptionPayload(eruption)
    );
  }

  /** A circle where a hero is about to be. Better not stay there. */
  private void foretell(Player hero) {
    Vec3 lead = hero.getKnownMovement().multiply(8, 0, 8);
    Vec3 at = SpellEntity.ground(
      level(),
      hero.position().add(lead).add(0, 1, 0)
    );
    omens.add(new Omen(at, realm(), tickCount + OMEN_TICKS));
    SpellEntity.show(Spell.MAGIC_CIRCLE, realm(), this, at);
  }

  private boolean fulfill(ServerLevel level, Omen omen) {
    if (tickCount < omen.tick) return false;
    SpellEntity.place(
      level,
      wrath(omen.realm),
      omen.realm,
      this,
      omen.at,
      damage(0.55F)
    );
    return true;
  }

  private static Spell wrath(Realm realm) {
    return switch (realm) {
      case HOLD -> Spell.KINGS_FALL;
      case EMBER -> Spell.METEOR;
      case TIDE -> Spell.ABYSS_TENTACLE;
      case FROST -> Spell.FROST_NOVA;
      case BRIAR -> Spell.ROOT_SNARE;
      case SUN -> Spell.SUNBEAM;
      case STORM -> Spell.THUNDER_STRIKE;
      case VOID -> Spell.VOID_HAND;
    };
  }

  /** The old king of a realm comes back for a single attack. */
  private void echo(Realm realm, LivingEntity target) {
    if (
      !(ModEntities.mob(realm.boss).create(level()) instanceof RealmMob ghost)
    ) return;
    float yaw = (realm.ordinal() + 0.5F) * SLICE;
    Vec3 at = target
      .position()
      .add(
        Vec3.directionFromRotation(0, yaw).scale(realm == Realm.VOID ? 10 : 8)
      );
    Vec3 out = at.subtract(arena()).multiply(1, 0, 1);
    double limit = Crownfall.RADIUS - 4;
    if (Crownfall.isHere(level()) && out.length() > limit) {
      at = arena().add(out.normalize().scale(limit));
    }
    at = SpellEntity.ground(level(), at.add(0, 1, 0));
    ghost.moveTo(at.x, at.y, at.z, yaw + 180, 0);
    ghost.haunt(memory(realm), target, damage(0.6F));
    level().addFreshEntity(ghost);
  }

  /** What everybody remembers about each of them. */
  private static String memory(Realm realm) {
    return switch (realm) {
      case HOLD -> "attack_ground_split";
      case EMBER -> "attack_fire_breath";
      case TIDE -> "attack_tentacle_slam";
      case FROST -> "attack_ice_breath";
      case BRIAR -> "cast_root_eruption";
      case SUN -> "cast_sunbeam";
      case STORM -> "cast_lightning_storm";
      case VOID -> "cast_void_beam";
    };
  }

  /** Several of them at once. */
  void echoes(int count) {
    if (getTarget() == null) return;
    List<Realm> realms = new ArrayList<>(List.of(Realm.values()));
    realms.remove(called());
    Collections.shuffle(realms);
    realms.subList(0, count).forEach(realm -> echo(realm, getTarget()));
  }

  /** One bolt from every point of his halo. */
  void crownfire() {
    LivingEntity target = getTarget();
    if (target == null) return;
    for (Realm realm : Realm.values()) {
      float turn = realm.ordinal() * 30 - 105;
      Vec3 point = new Vec3(
        -Mth.sin(turn * Mth.DEG_TO_RAD) * 2.4,
        4.7 + Mth.cos(turn * Mth.DEG_TO_RAD) * 2.4,
        -0.8
      );
      Vec3 from = position().add(point.yRot(-yBodyRot * Mth.DEG_TO_RAD));
      Vec3 way = target
        .position()
        .add(0, target.getBbHeight() * 0.5, 0)
        .subtract(from)
        .yRot(-(realm.ordinal() - 3.5F) * 7 * Mth.DEG_TO_RAD);
      SpellEntity.shootFrom(
        Spell.bolt(realm),
        realm,
        this,
        from,
        way,
        damage(0.5F)
      );
    }
  }

  // ---- his end ----

  @Override
  public void die(DamageSource source) {
    super.die(source);
    if (level().isClientSide || !isDeadOrDying()) return;
    entityData.set(CALLED, NOBODY);
    eruptions.clear();
    omens.clear();
    for (RealmMob other : level().getEntitiesOfClass(
      RealmMob.class,
      getBoundingBox().inflate(60)
    )) {
      if (other != this && other.isAlive()) other.vanish();
    }
  }

  // Nobody has to share his crown.
  @Override
  protected void dropCustomDeathLoot(
    ServerLevel level,
    DamageSource source,
    boolean hitByPlayer
  ) {
    super.dropCustomDeathLoot(level, source, hitByPlayer);
    for (int i = heroes().size(); i > 1; i--) {
      spawnAtLocation(ModItems.get("eightfold_crown"));
    }
  }

  // Once he is really gone, everybody feels it.
  @Override
  public void remove(RemovalReason reason) {
    if (level() instanceof ServerLevel level && isDeadOrDying() && !gone) {
      gone = true;
      for (ServerPlayer hero : level.players()) {
        if (hero.distanceTo(this) < 100) Heroes.award(hero, "first_king");
      }
      WorldAge.advance(level.getServer());
    }
    super.remove(reason);
  }
}
