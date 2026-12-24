package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.cutscene.Cutscenes;
import com.nexolith.fallencrowns.cutscene.Stage;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.MobKind.Movement;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.TownGuard;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Every creature of the realms. What it can do comes from its MobKind. */
public class RealmMob extends Monster implements GeoEntity {

  /** How long one animation takes to blend into the next. */
  private static final int BLEND_TICKS = 4;

  /** Long enough to see where a ghost stands before it strikes. */
  private static final int ECHO_TICKS = 16;

  private static final ResourceLocation TOUGHER = FallenCrowns.id("tougher");

  private static final EntityDataAccessor<Boolean> ENRAGED =
    SynchedEntityData.defineId(RealmMob.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Boolean> DORMANT =
    SynchedEntityData.defineId(RealmMob.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Boolean> ATTACKING =
    SynchedEntityData.defineId(RealmMob.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Boolean> ECHO =
    SynchedEntityData.defineId(RealmMob.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Float> POISE_LOST =
    SynchedEntityData.defineId(RealmMob.class, EntityDataSerializers.FLOAT);

  final List<Vec3> marks = new ArrayList<>();

  /** Set by a cutscene once its body is gone. */
  public boolean vanished;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final Map<Attack, Integer> cooldowns = new HashMap<>();
  private final MobKind kind;

  @Nullable
  private final ServerBossEvent bossBar;

  @Nullable
  private Attack attack;

  @Nullable
  private Attack memory;

  @Nullable
  private Stage stage;

  private boolean acting;
  private boolean onlyForShow;
  private int visibleFrom;
  private int attackTick;
  private int pause;
  private int waking;
  private int quietTicks;
  private boolean justSpawned;

  // Only for the walk animation: blocks per second, and how fast the legs go.
  private double pace;
  private double gait = 1;
  private boolean running;

  public RealmMob(EntityType<? extends RealmMob> type, Level level) {
    super(type, level);
    kind = kindOf(type);
    bossBar =
      kind.rank == Rank.MOB
        ? null
        : new ServerBossEvent(
            getDisplayName(),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.PROGRESS
          );
    // Far away castles are there, but nothing in them moves or checks this.
    if (bossBar != null) bossBar.setVisible(false);
    xpReward = switch (kind.rank) {
      case MOB -> 5 + kind.realm.tier();
      case MINI_BOSS -> 60 + kind.realm.tier() * 10;
      case BOSS -> 300 + kind.realm.tier() * 60;
    };
    if (kind.rank != Rank.MOB) setPersistenceRequired();
    if (kind.movement == Movement.FLY) {
      moveControl = new FlyingMoveControl(this, 20, true);
      setNoGravity(true);
    } else if (kind.movement == Movement.SWIM) {
      moveControl = new SmoothSwimmingMoveControl(
        this,
        85,
        20,
        0.1F,
        0.1F,
        false
      );
    }
    if (kind.realm == Realm.TIDE) setPathfindingMalus(PathType.WATER, 0);
    if (kind.realm == Realm.EMBER) {
      setPathfindingMalus(PathType.DANGER_FIRE, 0);
      setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }
  }

  // Minecraft asks for this before our own fields exist.
  private static MobKind kindOf(EntityType<?> type) {
    return MobKinds.get(EntityType.getKey(type).getPath());
  }

  static AttributeSupplier.Builder attributes(MobKind kind) {
    double steady = switch (kind.rank) {
      case MOB -> 0.15;
      case MINI_BOSS -> 0.8;
      case BOSS -> 1;
    };
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, kind.health)
      .add(Attributes.ATTACK_DAMAGE, kind.damage)
      .add(Attributes.MOVEMENT_SPEED, kind.speed)
      .add(Attributes.FLYING_SPEED, kind.speed)
      .add(
        Attributes.WATER_MOVEMENT_EFFICIENCY,
        kind.realm == Realm.TIDE ? 1 : 0
      )
      .add(Attributes.ARMOR, kind.armor)
      .add(Attributes.KNOCKBACK_RESISTANCE, steady)
      .add(Attributes.STEP_HEIGHT, kind.rank == Rank.MOB ? 0.6 : 1.1)
      .add(Attributes.FOLLOW_RANGE, kind.rank == Rank.MOB ? 28 : 48);
  }

  public MobKind kind() {
    return kind;
  }

  /** Whose magic it uses. */
  public Realm realm() {
    return kind.realm;
  }

  @Override
  protected void registerGoals() {
    MobKind kind = kindOf(getType());
    // The drowned walk on the sea floor.
    if (kind.realm != Realm.TIDE) goalSelector.addGoal(0, new FloatGoal(this));
    goalSelector.addGoal(1, new FightGoal(this, kind.keepsAway()));
    goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1));
    goalSelector.addGoal(
      5,
      switch (kind.movement) {
        case WALK -> new WaterAvoidingRandomStrollGoal(this, 0.7);
        case FLY -> new WaterAvoidingRandomFlyingGoal(this, 0.8);
        case SWIM -> new RandomSwimmingGoal(this, 0.8, 40);
      }
    );
    goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
    goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    targetSelector.addGoal(
      1,
      new HurtByTargetGoal(this, RealmMob.class).setAlertOthers()
    );
    targetSelector.addGoal(
      2,
      new NearestAttackableTargetGoal<>(this, Player.class, true)
    );
    targetSelector.addGoal(
      3,
      new NearestAttackableTargetGoal<>(this, TownGuard.class, true)
    );
  }

  @Override
  protected PathNavigation createNavigation(Level level) {
    return switch (kindOf(getType()).movement) {
      case WALK -> super.createNavigation(level);
      case FLY -> new FlyingPathNavigation(this, level);
      case SWIM -> new WaterBoundPathNavigation(this, level);
    };
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(ENRAGED, false);
    builder.define(DORMANT, false);
    builder.define(ATTACKING, false);
    builder.define(ECHO, false);
    builder.define(POISE_LOST, 0F);
  }

  // The first time a bandit sees you it measures you: more crowns, more fight.
  @Override
  public void setTarget(@Nullable LivingEntity target) {
    super.setTarget(target);
    if (!kind.bandit || !(target instanceof Player player)) return;
    if (level().isClientSide) return;
    int crowns = Powers.of(player).crowns();
    AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
    AttributeInstance damage = getAttribute(Attributes.ATTACK_DAMAGE);
    if (crowns == 0 || health.hasModifier(TOUGHER)) return;
    float left = getHealth() / getMaxHealth();
    health.addPermanentModifier(
      new AttributeModifier(
        TOUGHER,
        crowns * 0.3,
        Operation.ADD_MULTIPLIED_BASE
      )
    );
    damage.addPermanentModifier(
      new AttributeModifier(
        TOUGHER,
        crowns * 0.16,
        Operation.ADD_MULTIPLIED_BASE
      )
    );
    setHealth(left * getMaxHealth());
  }

  @Override
  public boolean killedEntity(ServerLevel level, LivingEntity victim) {
    if (victim instanceof Player && kind.extras.contains("taunt")) {
      triggerAnim("main", "taunt");
    }
    return super.killedEntity(level, victim);
  }

  @Override
  public SpawnGroupData finalizeSpawn(
    ServerLevelAccessor level,
    DifficultyInstance difficulty,
    MobSpawnType reason,
    @Nullable SpawnGroupData data
  ) {
    justSpawned = true;
    return super.finalizeSpawn(level, difficulty, reason, data);
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putBoolean("Dormant", isDormant());
    tag.putBoolean("Enraged", isEnraged());
    if (stage != null) {
      Stage.CODEC.encodeStart(NbtOps.INSTANCE, stage).ifSuccess(saved ->
        tag.put("Stage", saved)
      );
    }
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    entityData.set(DORMANT, tag.getBoolean("Dormant"));
    entityData.set(ENRAGED, tag.getBoolean("Enraged"));
    Stage.CODEC.parse(NbtOps.INSTANCE, tag.getCompound("Stage")).ifSuccess(
      saved -> stage = saved
    );
    if (bossBar != null) bossBar.setName(getDisplayName());
  }

  // ---- cutscenes ----

  /** Where the films of this boss play, once it had one. */
  @Nullable
  public Stage stage() {
    return stage;
  }

  public boolean isActing() {
    return acting;
  }

  /** Takes its place and stands still until the film is over. */
  public void act(Stage stage) {
    this.stage = stage;
    acting = true;
    stopAttack();
    getNavigation().stop();
    setDeltaMovement(Vec3.ZERO);
    Vec3 pos = stage.origin();
    moveTo(pos.x, pos.y, pos.z, stage.yaw(), 0);
    yBodyRot = stage.yaw();
    yHeadRot = stage.yaw();
  }

  public void play(String animation) {
    entityData.set(DORMANT, false);
    triggerAnim("main", animation);
  }

  public void stopActing(@Nullable Player target) {
    acting = false;
    if (onlyForShow) {
      discard();
      return;
    }
    entityData.set(DORMANT, false);
    pause = 20;
    if (target != null && !target.isCreative()) setTarget(target);
  }

  public void setDormant() {
    entityData.set(DORMANT, true);
  }

  /** Disappears without loot at the end of its film. */
  public void onlyForShow() {
    onlyForShow = true;
  }

  /** Not here yet, or not here anymore. */
  public boolean isAway() {
    return vanished || (kind.hides && (isDormant() || tickCount < visibleFrom));
  }

  // It would be seen for a moment while it blends into its first animation.
  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (DORMANT.equals(key) && !isDormant()) {
      visibleFrom = tickCount + BLEND_TICKS + 1;
    }
  }

  // ---- ghosts ----

  /** A ghost comes back for one single attack. Nobody can hurt it. */
  public boolean isEcho() {
    return entityData.get(ECHO);
  }

  void haunt(String animation, LivingEntity target, double damage) {
    entityData.set(ECHO, true);
    memory = kind.attacks
      .stream()
      .filter(option -> option.animation().equals(animation))
      .findFirst()
      .orElseThrow();
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
    setNoAi(true);
    setInvulnerable(true);
    setTarget(target);
    faceTarget(360);
  }

  private void tickEcho() {
    if (attack != null) {
      tickAttack();
    } else if (memory == null || getTarget() == null) {
      vanish();
    } else if (tickCount >= ECHO_TICKS) {
      Attack once = memory;
      memory = null;
      begin(once);
    }
  }

  /** Gone in a cloud of light. */
  void vanish() {
    if (level() instanceof ServerLevel level) {
      level.sendParticles(
        ModParticles.of(kind.realm, "wisp"),
        getX(),
        getY(0.5),
        getZ(),
        60,
        getBbWidth() * 0.5,
        getBbHeight() * 0.3,
        getBbWidth() * 0.5,
        0.05
      );
    }
    discard();
  }

  @Override
  public boolean shouldBeSaved() {
    return !isEcho() && super.shouldBeSaved();
  }

  @Override
  public boolean isPickable() {
    return !isEcho() && super.isPickable();
  }

  @Override
  public boolean isPushable() {
    return !isEcho() && super.isPushable();
  }

  // ---- state ----

  public boolean isEnraged() {
    return entityData.get(ENRAGED);
  }

  public boolean isDormant() {
    return entityData.get(DORMANT);
  }

  public boolean isAttacking() {
    return entityData.get(ATTACKING);
  }

  /** From 0 to 1, for the stagger bar. */
  public float poiseLost() {
    return entityData.get(POISE_LOST);
  }

  public void setPoiseLost(float amount) {
    entityData.set(POISE_LOST, amount);
    quietTicks = 0;
  }

  public void onStaggered() {
    stopAttack();
    setPoiseLost(0);
    getNavigation().stop();
    triggerAnim("main", "stagger");
  }

  // Minecraft allows 1024 health and not more. Whoever should have more takes
  // less damage instead.
  private float endurance() {
    AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
    double wanted = health.getBaseValue();
    for (AttributeModifier modifier : health.getModifiers()) {
      if (modifier.operation() == Operation.ADD_MULTIPLIED_BASE) {
        wanted += health.getBaseValue() * modifier.amount();
      }
    }
    return (float) Math.max(1, wanted / getMaxHealth());
  }

  @Override
  public boolean hurt(DamageSource source, float amount) {
    boolean always = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    return super.hurt(source, always ? amount : amount / endurance());
  }

  float damage(float power) {
    float base = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * power;
    return isEnraged() ? base * 1.2F : base;
  }

  Vec3 facing() {
    return Vec3.directionFromRotation(0, yBodyRot);
  }

  boolean canStrike(LivingEntity target) {
    return (
      target != this &&
      target.isAlive() &&
      !target.isSpectator() &&
      (!(target instanceof Enemy) || target == getTarget()) &&
      !(target instanceof Player player && player.isCreative()) &&
      hasLineOfSight(target)
    );
  }

  boolean strike(LivingEntity target, float power, double knockback) {
    target.invulnerableTime = 0;
    if (!target.hurt(damageSources().mobAttack(this), damage(power))) {
      return false;
    }
    if (kind.rank != Rank.MOB || random.nextInt(3) == 0) {
      realm().strike(target, kind.isBoss() ? 2 : 1);
    }
    target.knockback(knockback, getX() - target.getX(), getZ() - target.getZ());
    return true;
  }

  void faceTarget(float maxTurn) {
    LivingEntity target = getTarget();
    if (target == null) return;
    double dx = target.getX() - getX();
    double dz = target.getZ() - getZ();
    float wanted = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
    setYRot(Mth.approachDegrees(getYRot(), wanted, maxTurn));
    yBodyRot = getYRot();
    yHeadRot = getYRot();
  }

  // ---- fighting ----

  boolean isBusy() {
    return attack != null;
  }

  boolean isPausing() {
    return pause > 0;
  }

  /** Picks a random attack that fits the distance. */
  boolean tryAttack(LivingEntity target) {
    double distance = distanceTo(target) - target.getBbWidth() / 2;
    List<Attack> options = kind.attacks
      .stream()
      .filter(
        option ->
          distance >= option.minRange() &&
          distance <= option.maxRange() + getBbWidth() / 2 &&
          (!option.enragedOnly() || isEnraged()) &&
          cooldowns.getOrDefault(option, 0) <= tickCount
      )
      .toList();
    if (options.isEmpty()) return false;

    int roll = random.nextInt(options.stream().mapToInt(Attack::weight).sum());
    for (Attack option : options) {
      roll -= option.weight();
      if (roll < 0) {
        begin(option);
        break;
      }
    }
    return true;
  }

  void begin(Attack next) {
    attack = next;
    attackTick = -BLEND_TICKS;
    entityData.set(ATTACKING, true);
    cooldowns.put(next, tickCount + next.cooldown());
    getNavigation().stop();
    triggerAnim("main", next.animation());
  }

  private void stopAttack() {
    attack = null;
    entityData.set(ATTACKING, false);
    pause = switch (kind.rank) {
      case MOB -> 14 + random.nextInt(16);
      case MINI_BOSS -> 10 + random.nextInt(12);
      case BOSS -> isEnraged()
        ? 5 + random.nextInt(7)
        : 10 + random.nextInt(12);
    };
  }

  private void tickAttack() {
    attackTick++;
    if (attackTick <= attack.commitTick()) faceTarget(attackTick < 4 ? 40 : 12);
    for (Attack.Step step : attack.steps()) {
      if (step.runsAt(attackTick)) step.action().accept(this);
      if (attack == null) return; // staggered in the middle of it
    }
    if (attackTick >= attack.length()) stopAttack();
  }

  // Asleep or staggered: no walking, no thinking.
  @Override
  protected boolean isImmobile() {
    return (
      super.isImmobile() ||
      isDormant() ||
      acting ||
      waking > 0 ||
      hasEffect(Stagger.STAGGERED)
    );
  }

  @Override
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide) return;

    if (bossBar != null) {
      bossBar.setProgress(getHealth() / getMaxHealth());
      bossBar.setVisible(
        !isDormant() && !acting && !isEcho() && getTarget() != null
      );
    }
    if (isDeadOrDying() || acting) return;
    if (isEcho()) {
      tickEcho();
      return;
    }
    if (justSpawned && tickCount > 1) {
      justSpawned = false;
      if (kind.extras.contains("spawn")) triggerAnim("main", "spawn");
    }
    if (++quietTicks > 100 && poiseLost() > 0) setPoiseLost(0);

    if (isDormant()) {
      if (waking > 0) {
        if (--waking == 0) entityData.set(DORMANT, false);
      } else if (tickCount % 10 == 0) lookForIntruders();
      return;
    }
    if (pause > 0) pause--;
    if (attack != null) tickAttack();
    else if (kind.enrages && !isEnraged() && getHealth() < getMaxHealth() / 2) {
      enrage();
    }
    if (getTarget() == null) {
      if (tickCount % 40 == 0) huntHunted();
      if (tickCount % 20 == 0 && kind.rank != Rank.MOB) recover();
    }
  }

  // Dying or running away doesn't leave a boss half beaten.
  private void recover() {
    heal(getMaxHealth() * 0.02F);
    if (getHealth() > getMaxHealth() * 0.9F) entityData.set(ENRAGED, false);
  }

  private void lookForIntruders() {
    Player player = level().getNearestPlayer(this, kind.isBoss() ? 14 : 7);
    if (player == null || player.isCreative() || player.isSpectator()) return;
    if (!hasLineOfSight(player)) return;
    if (kind.isBoss() && Cutscenes.onApproach(this)) return;
    waking = kind.awakenTicks + BLEND_TICKS;
    setTarget(player);
    faceTarget(360);
    triggerAnim("main", kind.awaken);
    playSound(ModSounds.RISE.get(), 1, kind.isBoss() ? 0.9F : 1.1F);
  }

  private void enrage() {
    entityData.set(ENRAGED, true);
    begin(MobKinds.ENRAGE.get(kind.id));
    addEffect(
      new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2, true, false)
    );
  }

  private void huntHunted() {
    for (Player player : level().players()) {
      if (
        player.hasEffect(ModEffects.HUNTED) &&
        !player.isCreative() &&
        !player.isSpectator() &&
        distanceTo(player) < 48
      ) {
        setTarget(player);
        return;
      }
    }
  }

  @Override
  public boolean isInvulnerableTo(DamageSource source) {
    return (
      super.isInvulnerableTo(source) ||
      (isDormant() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) ||
      source.is(DamageTypeTags.IS_FALL)
    );
  }

  @Override
  public void startSeenByPlayer(ServerPlayer player) {
    super.startSeenByPlayer(player);
    if (bossBar != null) bossBar.addPlayer(player);
  }

  @Override
  public void stopSeenByPlayer(ServerPlayer player) {
    super.stopSeenByPlayer(player);
    if (bossBar != null) bossBar.removePlayer(player);
  }

  @Override
  public void setCustomName(@Nullable Component name) {
    super.setCustomName(name);
    if (bossBar != null) bossBar.setName(getDisplayName());
  }

  @Override
  public boolean fireImmune() {
    return kind.realm == Realm.EMBER || super.fireImmune();
  }

  @Override
  public boolean isPushedByFluid() {
    return kind.realm != Realm.TIDE;
  }

  @Override
  public boolean removeWhenFarAway(double distance) {
    return kind.rank == Rank.MOB && super.removeWhenFarAway(distance);
  }

  @Override
  public boolean canUsePortal(boolean allowPassengers) {
    return !kind.isBoss() && super.canUsePortal(allowPassengers);
  }

  // No boats and minecarts for bosses.
  @Override
  protected boolean canRide(Entity vehicle) {
    return kind.rank == Rank.MOB && super.canRide(vehicle);
  }

  // Minecraft only gives walking creatures their full speed.
  @Override
  public void travel(Vec3 input) {
    boolean flies = kind.movement == Movement.FLY;
    boolean swims = kind.movement == Movement.SWIM && isInWater();
    if ((!flies && !swims) || !isControlledByLocalInstance()) {
      super.travel(input);
      return;
    }
    moveRelative(flies ? 0.075F : 0.025F, input);
    move(MoverType.SELF, getDeltaMovement());
    setDeltaMovement(getDeltaMovement().scale(0.9));
  }

  @Override
  public void die(DamageSource source) {
    super.die(source);
    if (level().isClientSide || !isDeadOrDying()) return;
    stopAttack();
    triggerAnim("main", "death");
    // The fall of a boss is part of its film.
    if (kind.rank == Rank.MINI_BOSS) {
      playSound(ModSounds.FALL.get(), 1, 1.3F);
    }
  }

  @Override
  protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    if (kind.isBoss()) Cutscenes.onDefeat(this);
    super.dropAllDeathLoot(level, source);
  }

  // The death animation has to finish before the body disappears.
  @Override
  protected void tickDeath() {
    deathTime++;
    if (
      !acting &&
      deathTime >= kind.deathTicks + BLEND_TICKS &&
      !level().isClientSide &&
      !isRemoved()
    ) {
      level().broadcastEntityEvent(this, (byte) 60);
      remove(Entity.RemovalReason.KILLED);
    }
  }

  // Wings, tails and big swords reach far out of the hit box.
  @Override
  public AABB getBoundingBoxForCulling() {
    return getBoundingBox().inflate(kind.isBoss() ? 6 : 2);
  }

  // ---- sounds ----

  @Override
  protected SoundEvent getAmbientSound() {
    if (isDormant()) return null;
    return kind.bandit
      ? SoundEvents.PILLAGER_AMBIENT
      : kind.voice().ambient.get();
  }

  @Override
  protected SoundEvent getHurtSound(DamageSource source) {
    return kind.bandit ? SoundEvents.PILLAGER_HURT : kind.voice().hurt.get();
  }

  @Override
  protected SoundEvent getDeathSound() {
    return kind.bandit ? SoundEvents.PILLAGER_DEATH : kind.voice().death.get();
  }

  @Override
  public float getVoicePitch() {
    return switch (kind.rank) {
      case MOB -> super.getVoicePitch();
      case MINI_BOSS -> 0.75F;
      case BOSS -> 0.55F;
    };
  }

  // ---- animation ----

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    AnimationController<RealmMob> main = new AnimationController<>(
      this,
      "main",
      BLEND_TICKS,
      this::animate
    );
    for (Attack option : kind.attacks) trigger(main, option.animation());
    for (String extra : kind.extras) trigger(main, extra);
    trigger(main, "stagger");
    if (kind.isBoss()) trigger(main, "entrance");
    main.triggerableAnim(
      "death",
      RawAnimation.begin().thenPlayAndHold("death")
    );
    if (!kind.awaken.isEmpty()) trigger(main, kind.awaken);
    if (kind.enrages) trigger(main, MobKinds.ENRAGE.get(kind.id).animation());
    // Attacks keep their own speed, or the hits wouldn't match what you see.
    main.setAnimationSpeedHandler(mob ->
      mob.isDeadOrDying() || main.isPlayingTriggeredAnimation() ? 1.0 : mob.gait
    );
    // The hit marks in the files are only notes, see MobKinds.
    main.setCustomInstructionKeyframeHandler(mark -> {});
    controllers.add(main);
  }

  private static void trigger(
    AnimationController<RealmMob> controller,
    String name
  ) {
    controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
  }

  private PlayState animate(AnimationState<RealmMob> state) {
    if (isDeadOrDying()) {
      return state.setAndContinue(
        RawAnimation.begin().thenPlayAndHold("death")
      );
    }
    if (isDormant() && !kind.sleep.isEmpty()) {
      return state.setAndContinue(RawAnimation.begin().thenLoop(kind.sleep));
    }
    if (isStanding()) {
      return state.setAndContinue(RawAnimation.begin().thenLoop(kind.idle));
    }
    return state.setAndContinue(
      RawAnimation.begin().thenLoop(running ? kind.run : kind.walk)
    );
  }

  private boolean isStanding() {
    return pace < 0.15 && kind.movement == Movement.WALK;
  }

  @Override
  public void tick() {
    super.tick();
    if (level().isClientSide) updatePace();
  }

  // Everything changes slowly here, because positions arrive in small jumps and
  // the legs would jump along.
  private void updatePace() {
    double speed = position().subtract(xo, yo, zo).horizontalDistance() * 20;
    pace = Mth.lerp(0.3, pace, speed);
    double fast = (kind.walkSpeed + kind.runSpeed) / 2;
    running = !kind.run.isEmpty() && pace > (running ? fast * 0.85 : fast);
    double wanted =
      isStanding() || kind.movement != Movement.WALK
        ? 1
        : pace / (running ? kind.runSpeed : kind.walkSpeed);
    gait = Mth.lerp(0.06, gait, Mth.clamp(wanted, 0.5, 2.5));
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }

  @Override
  protected void playStepSound(BlockPos pos, BlockState state) {
    if (kind.rank != Rank.MOB) {
      playSound(
        ModSounds.HEAVY_STEP.get(),
        kind.isBoss() ? 1 : 0.45F,
        kind.isBoss() ? 0.85F : 1.15F
      );
      return;
    }
    switch (kind.voice()) {
      case UNDEAD -> playSound(SoundEvents.SKELETON_STEP, 0.25F, 1);
      case INSECT -> playSound(SoundEvents.SPIDER_STEP, 0.25F, 0.8F);
      default -> super.playStepSound(pos, state);
    }
  }
}
