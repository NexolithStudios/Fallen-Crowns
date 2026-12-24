package com.nexolith.fallencrowns.mount;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.mixin.JumpAccessor;
import com.nexolith.fallencrowns.mount.MountKind.Blow;
import com.nexolith.fallencrowns.net.RidingPayload;
import com.nexolith.fallencrowns.net.RidingPayload.Signal;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.quest.TownGuard;
import com.nexolith.fallencrowns.quest.Townsfolk;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Tales;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A creature that can be tamed and ridden. */
public class Mount extends TamableAnimal implements GeoEntity {

  public static final int MAX_BOND = 10;

  protected static final int BLEND_TICKS = 5;
  private static final int FULL_TICKS = 600; // until it is hungry again
  private static final int LIES_FOR = 50;
  private static final int BOND_STEP = 20;
  private static final int TAKEOFF_TICKS = 12;
  private static final int HOME_RANGE = 24;
  private static final double BLOCKS_PER_BOND = 80;

  private static final EntityDataAccessor<Boolean> SADDLED =
    SynchedEntityData.defineId(Mount.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Boolean> FLYING =
    SynchedEntityData.defineId(Mount.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Integer> BOND =
    SynchedEntityData.defineId(Mount.class, EntityDataSerializers.INT);

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  /** Counts how often it was called. Older copies of it vanish, see Stables. */
  int version;

  /** Where it flies to when nobody rides it. Without a goal it lands. */
  @Nullable
  private Vec3 flightGoal;

  private boolean hurry;

  @Nullable
  private Blow blow;

  @Nullable
  private BlockPos home;

  private int blowTick;
  private int pause;
  private int full;
  private int airTicks;
  private int holdsOnFor;
  private boolean sinks;
  private boolean flying; // what this side knows, see onSyncedDataUpdated
  private boolean roams;
  private double ridden;

  // Blocks per second, forward and up.
  private Vec3 spot = Vec3.ZERO;
  private double step;
  private double pace;
  private double climb;
  private double gait = 1;
  private float roll;
  private float rollBefore;
  private float tilt;
  private float tiltBefore;
  private float swayUp;
  private float swayTilt;

  public Mount(EntityType<? extends Mount> type, Level level) {
    super(type, level);
    lookControl = new LookControl(this) {
      // In the air the nose points where it flies, not at you.
      @Override
      public void tick() {
        if (!isFlying()) super.tick();
      }

      @Override
      protected boolean resetXRotOnTick() {
        return !isGliding();
      }
    };
    if (kind().swims()) {
      moveControl = new SmoothSwimmingMoveControl(
        this,
        85,
        10,
        0.1F,
        0.1F,
        true
      );
      setPathfindingMalus(PathType.WATER, 0);
    }
  }

  public MountKind kind() {
    return MountKind.of(getType());
  }

  public static AttributeSupplier.Builder attributes(MountKind kind) {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, kind.health)
      .add(Attributes.ATTACK_DAMAGE, kind.damage)
      .add(Attributes.MOVEMENT_SPEED, kind.walk)
      .add(Attributes.ARMOR, 6)
      .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
      .add(Attributes.STEP_HEIGHT, 1.1)
      .add(Attributes.SAFE_FALL_DISTANCE, 9)
      .add(Attributes.FOLLOW_RANGE, 32);
  }

  @Override
  protected void registerGoals() {
    MountKind kind = kind();
    if (!kind.swims()) goalSelector.addGoal(0, new FloatGoal(this));
    goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
    goalSelector.addGoal(2, new MountFightGoal(this));
    goalSelector.addGoal(3, new FollowHeroGoal(this));
    if (kind.shy) {
      goalSelector.addGoal(
        4,
        new AvoidEntityGoal<>(
          this,
          Player.class,
          9,
          0.8,
          1,
          player -> !isTame() && !player.isShiftKeyDown() && !holdsFood(player)
        )
      );
    }
    goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.7));
    goalSelector.addGoal(
      6,
      kind.swims()
        ? new RandomSwimmingGoal(this, 0.7, 40)
        : new WaterAvoidingRandomStrollGoal(this, strollSpeed()) {
            // Whoever waits for its hero doesn't walk all over him.
            @Override
            public boolean canUse() {
              return !follows() && super.canUse();
            }
          }
    );
    if (kind.swims()) {
      goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8, 200));
    }
    goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
    goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
    targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    if (kind.fightsBack) {
      targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }
  }

  protected double strollSpeed() {
    return 0.6;
  }

  @Override
  protected PathNavigation createNavigation(Level level) {
    return kind().swims()
      ? new AmphibiousPathNavigation(this, level)
      : super.createNavigation(level);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(SADDLED, false);
    builder.define(FLYING, false);
    builder.define(BOND, 0);
  }

  // The rider's own game decides when it takes off and lands. What the server
  // says about that is always a bit too late for him.
  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (!FLYING.equals(key) || !level().isClientSide) return;
    if (!isControlledByLocalInstance()) flying = entityData.get(FLYING);
    else if (entityData.get(FLYING) != flying) entityData.set(FLYING, flying);
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putBoolean("Saddled", isSaddled());
    tag.putBoolean("Flying", isFlying());
    tag.putInt("Bond", entityData.get(BOND));
    tag.putInt("Full", full);
    tag.putBoolean("Roams", roams);
    tag.putInt("Version", version);
    if (home != null) tag.putLong("Home", home.asLong());
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    entityData.set(SADDLED, tag.getBoolean("Saddled"));
    setFlying(tag.getBoolean("Flying"));
    entityData.set(BOND, tag.getInt("Bond"));
    full = tag.getInt("Full");
    roams = tag.getBoolean("Roams");
    version = tag.getInt("Version");
    if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
    growStronger();
    if (tag.contains("Health")) setHealth(tag.getFloat("Health"));
  }

  // ---- what it is like ----

  public boolean isSaddled() {
    return entityData.get(SADDLED);
  }

  public boolean isFlying() {
    return entityData.get(FLYING);
  }

  /** Young dragons are smaller than the others. */
  public float size() {
    return 1;
  }

  public boolean canCarry() {
    return true;
  }

  public boolean isAsleep() {
    return false;
  }

  public boolean isWild() {
    return !isTame();
  }

  protected Component species() {
    return getType().getDescription();
  }

  @Override
  protected Component getTypeName() {
    return species();
  }

  public void setHome(@Nullable BlockPos home) {
    this.home = home;
    if (home == null) clearRestriction();
    else restrictTo(home, HOME_RANGE);
  }

  @Nullable
  public BlockPos home() {
    return home;
  }

  // ---- bond ----

  /** From 0 to 10. It grows with every meal, every ride and every fight. */
  public int bondLevel() {
    return Math.min(
      MAX_BOND,
      (int) Math.sqrt(entityData.get(BOND) / (double) BOND_STEP)
    );
  }

  /** How far it is on the way to the next level. */
  public float bondProgress() {
    int level = bondLevel();
    if (level == MAX_BOND) return 1;
    float from = level * level * BOND_STEP;
    float to = (level + 1) * (level + 1) * BOND_STEP;
    return (entityData.get(BOND) - from) / (to - from);
  }

  public void addBond(int points) {
    if (!isTame() || bondLevel() == MAX_BOND) return;
    int before = bondLevel();
    entityData.set(BOND, entityData.get(BOND) + points);
    if (bondLevel() == before) return;
    growStronger();
    level().broadcastEntityEvent(this, (byte) 7); // hearts
    if (getOwner() instanceof ServerPlayer owner) {
      owner.displayClientMessage(
        Component.translatable(
          "message.fallencrowns.mount.bond",
          getDisplayName(),
          bondLevel()
        ),
        true
      );
      owner.playNotifySound(ModSounds.SKILL.get(), SoundSource.NEUTRAL, 1, 1);
    }
  }

  /** Health and strength for its size and its bond. */
  protected void growStronger() {
    if (level().isClientSide) return;
    double more = 1 + bondLevel() * 0.06;
    float left = getHealth() / getMaxHealth();
    getAttribute(Attributes.MAX_HEALTH).setBaseValue(
      Math.round(kind().health * more * strength())
    );
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(
      kind().damage * more * strength()
    );
    setHealth(left * getMaxHealth());
  }

  protected double strength() {
    return 1;
  }

  // ---- meals, saddles and orders ----

  @Override
  public boolean isFood(ItemStack stack) {
    return stack.is(
      TagKey.create(Registries.ITEM, FallenCrowns.id("food/" + kind().id))
    );
  }

  private boolean holdsFood(LivingEntity player) {
    return isFood(player.getMainHandItem()) || isFood(player.getOffhandItem());
  }

  @Override
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);
    if (isFood(stack) && canBeFed(player)) {
      if (!level().isClientSide) feed(player, stack);
      return InteractionResult.sidedSuccess(level().isClientSide);
    }
    if (!isTame() || hand == InteractionHand.OFF_HAND) {
      return InteractionResult.PASS;
    }
    if (!isOwnedBy(player)) {
      return isVehicle() && hop(player, false)
        ? InteractionResult.sidedSuccess(level().isClientSide)
        : InteractionResult.PASS;
    }
    if (level().isClientSide) return InteractionResult.CONSUME;

    if (isSaddle(stack) && canCarry() && !isSaddled()) {
      stack.consume(1, player);
      entityData.set(SADDLED, true);
      playSound(SoundEvents.HORSE_SADDLE, 1, 0.8F);
    } else if (player.isSecondaryUseActive()) {
      if (stack.is(Items.SHEARS) && isSaddled()) takeSaddleOff();
      else nextOrder(player);
    } else if (!canCarry()) tell(player, "too_young");
    else if (!isSaddled()) tell(player, "no_saddle");
    else hop(player, true);
    return InteractionResult.CONSUME;
  }

  private boolean isSaddle(ItemStack stack) {
    return stack.is(ModItems.get("riding_saddle")) || stack.is(Items.SADDLE);
  }

  protected boolean canBeFed(Player player) {
    if (isTame()) return full <= 0 || getHealth() < getMaxHealth();
    return kind().tameChance > 0 && getTarget() == null;
  }

  private void feed(Player player, ItemStack stack) {
    if (
      !isTame() && player instanceof ServerPlayer hero && !Stables.hasRoom(hero)
    ) return;
    stack.consume(1, player);
    playSound(SoundEvents.GENERIC_EAT, 1, 0.8F);
    if (pace < 0.5 && !isFlying() && !isInSittingPose()) {
      triggerAnim("main", "eat");
    }
    if (isTame()) {
      heal(getMaxHealth() * 0.12F);
      if (full <= 0) {
        full = FULL_TICKS;
        addBond(5);
        onMeal();
      }
      level().broadcastEntityEvent(this, (byte) 18); // the hearts of breeding
      return;
    }
    if (random.nextInt(kind().tameChance) != 0) {
      level().broadcastEntityEvent(this, (byte) 6);
      return;
    }
    tame(player);
    level().broadcastEntityEvent(this, (byte) 7);
    if (player instanceof ServerPlayer hero) {
      Stables.add(hero, this);
      Heroes.award(hero, "tamed_mount");
      Tales.meet(hero, getType());
      Heroes.addXp(hero, 60);
    }
  }

  protected void onMeal() {}

  @Override
  public void tame(Player player) {
    super.tame(player);
    setPersistenceRequired();
    setTarget(null);
    getNavigation().stop();
    setHome(null);
    playSound(kind().roar.get(), 1, kind().pitch);
  }

  private void takeSaddleOff() {
    entityData.set(SADDLED, false);
    ejectPassengers();
    playSound(SoundEvents.SHEEP_SHEAR, 1, 0.8F);
    spawnAtLocation(ModItems.get("riding_saddle"));
  }

  /** Follow me, stay here, or look after this place. */
  private void nextOrder(Player player) {
    if (isOrderedToSit()) {
      setOrderedToSit(false);
      roams = true;
      setHome(blockPosition());
      tell(player, "roam");
    } else if (roams) {
      roams = false;
      setHome(null);
      tell(player, "follow");
    } else {
      setOrderedToSit(true);
      getNavigation().stop();
      setTarget(null);
      tell(player, "stay");
    }
    playSound(kind().ambient.get(), 0.7F, kind().pitch);
  }

  void followAgain() {
    roams = false;
    setOrderedToSit(false);
    setInSittingPose(false);
    setHome(null);
  }

  boolean follows() {
    return isTame() && !roams && !isOrderedToSit() && !isVehicle();
  }

  private void tell(Player player, String what) {
    player.displayClientMessage(
      Component.translatable(
        "message.fallencrowns.mount." + what,
        getDisplayName()
      ),
      true
    );
  }

  // ---- riding ----

  private boolean hop(Player player, boolean first) {
    if (getPassengers().size() >= kind().seats) return false;
    if (first && isVehicle()) return false;
    if (level().isClientSide) return true;
    setOrderedToSit(false);
    setInSittingPose(false);
    getNavigation().stop();
    setTarget(null);
    player.setYRot(getYRot());
    player.setXRot(0);
    return player.startRiding(this);
  }

  @Nullable
  @Override
  public LivingEntity getControllingPassenger() {
    return isSaddled() &&
      getFirstPassenger() instanceof Player player &&
      isOwnedBy(player)
      ? player
      : null;
  }

  @Override
  protected boolean canAddPassenger(Entity passenger) {
    return getPassengers().size() < kind().seats;
  }

  @Override
  protected Vec3 getPassengerAttachmentPoint(
    Entity passenger,
    EntityDimensions dimensions,
    float scale
  ) {
    MountKind kind = kind();
    double back = kind.seatBack + getPassengers().indexOf(passenger) * 0.75;
    return new Vec3(0, kind.seatUp, -back)
      .scale(size())
      .yRot(-yBodyRot * Mth.DEG_TO_RAD);
  }

  @Override
  protected Vec3 getRiddenInput(Player rider, Vec3 input) {
    float forward = rider.zza;
    return new Vec3(rider.xxa * 0.4, 0, forward > 0 ? forward : forward * 0.4);
  }

  @Override
  protected float getRiddenSpeed(Player rider) {
    float speed = (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    return rider.isSprinting() ? speed : speed * 0.55F;
  }

  // Lets the rider sprint. The game keeps that to camels otherwise.
  @Override
  public boolean canSprint() {
    return true;
  }

  // Runs on the rider's side, which moves, and on the server, which watches.
  @Override
  protected void tickRidden(Player rider, Vec3 input) {
    super.tickRidden(rider, input);
    boolean jumps = ((JumpAccessor) rider).fallencrowns$isJumping();
    float off = Mth.wrapDegrees(rider.getYRot() - getYRot());
    if (!isGliding()) {
      setYRot(getYRot() + Mth.clamp(off * 0.35F, -14, 14));
      setXRot(Mth.lerp(0.2F, getXRot(), 0));
    }
    yBodyRot = getYRot();
    yHeadRot = getYRot() + Mth.clamp(off, -40, 40);
    if (isFlying()) return;
    if (!jumps || !isControlledByLocalInstance()) return;
    if (kind().flies() && (onGround() || isInWater())) takeOff();
    else if (kind().jump > 0 && onGround() && !isInWater()) jump(input);
  }

  /** The game of the rider tells the server what he did. */
  public void onSignal(Signal signal) {
    switch (signal) {
      case ATTACK -> onAttackKey(true);
      case STOP_ATTACK -> onAttackKey(false);
      case TAKE_OFF -> takeOff();
      case LAND -> touchDown();
      case JUMP -> triggerAnim("main", "jump");
    }
  }

  private void tellServer(Signal signal) {
    PacketDistributor.sendToServer(new RidingPayload(signal));
  }

  private void jump(Vec3 input) {
    tellServer(Signal.JUMP);
    Vec3 way = Vec3.directionFromRotation(0, getYRot()).scale(input.z * 0.35);
    setDeltaMovement(getDeltaMovement().add(way.x, 0, way.z));
    setDeltaMovement(getDeltaMovement().with(Direction.Axis.Y, kind().jump));
    hasImpulse = true;
    setOnGround(false);
  }

  /** In the air or deep in the water it moves in every direction. */
  public boolean isGliding() {
    return isFlying() || (kind().swims() && isInWater());
  }

  @Override
  public void travel(Vec3 input) {
    if (!isGliding() || !isControlledByLocalInstance()) {
      super.travel(input);
      return;
    }
    if (getControllingPassenger() instanceof Player rider) {
      boolean jumps = ((JumpAccessor) rider).fallencrowns$isJumping();
      float up = (jumps ? 1 : 0) - (sinks ? 1 : 0);
      Flight.steer(
        this,
        new Flight.Wish(
          rider.zza > 0 ? 1 : rider.zza,
          rider.xxa,
          up,
          rider.isSprinting(),
          rider.getYRot(),
          rider.getXRot()
        )
      );
    } else if (isFlying()) {
      Flight.steer(
        this,
        flightGoal == null
          ? new Flight.Wish(0, 0, -0.9F, false, getYRot(), 0)
          : Flight.towards(this, flightGoal, hurry)
      );
    } else {
      moveRelative(0.03F, input);
      move(MoverType.SELF, getDeltaMovement());
      setDeltaMovement(getDeltaMovement().scale(0.9));
      return;
    }
    leaveTheWater();
    move(MoverType.SELF, getDeltaMovement());
    resetFallDistance();
  }

  // A swimmer jumps out of the waves, but it can't fly.
  private void leaveTheWater() {
    if (isFlying() || getFluidHeight(FluidTags.WATER) > 0.6) {
      return;
    }
    setDeltaMovement(getDeltaMovement().add(0, -0.06, 0));
  }

  // ---- in the air ----

  public void takeOff() {
    if (isFlying() || !kind().flies()) return;
    setFlying(true);
    airTicks = 0;
    setDeltaMovement(getDeltaMovement().add(0, 0.55, 0));
    if (level().isClientSide) {
      tellServer(Signal.TAKE_OFF);
      return;
    }
    triggerAnim("main", "takeoff");
    playSound(ModSounds.FLAP.get(), 1.2F * size(), 0.9F);
    dust(24);
    if (getControllingPassenger() instanceof ServerPlayer hero) {
      Heroes.award(hero, "first_flight");
    }
  }

  private void setFlying(boolean flying) {
    this.flying = flying;
    entityData.set(FLYING, flying);
    setNoGravity(flying); // or the server would call its rider a cheater
  }

  void flyTo(Vec3 goal, boolean hurry) {
    takeOff();
    flightGoal = goal;
    this.hurry = hurry;
  }

  void land() {
    flightGoal = null;
  }

  /** On the rider's side: the sneak key is down. */
  public void sink(boolean sinks) {
    this.sinks = sinks;
  }

  /** Shift brought it down. It lets you off at the next press. */
  boolean holdsOn() {
    return isFlying() || holdsOnFor > 0;
  }

  private void tickFlight() {
    LivingEntity rider = getControllingPassenger();
    // The key flickers when packets come late, so a moment of peace has to do.
    if (rider == null) holdsOnFor = 0;
    else if (rider.isShiftKeyDown()) holdsOnFor = Math.min(8, holdsOnFor * 8);
    else if (holdsOnFor > 0) holdsOnFor--;
    if (!isFlying()) return;
    airTicks++;
    resetFallDistance();
    boolean decides = level().isClientSide
      ? isControlledByLocalInstance()
      : !(rider instanceof Player);
    if (!decides || airTicks < TAKEOFF_TICKS || !isOverGround()) return;
    boolean stays =
      rider == null
        ? flightGoal != null
        : ((JumpAccessor) rider).fallencrowns$isJumping();
    if (!stays) touchDown();
  }

  private void touchDown() {
    if (!isFlying()) return;
    setFlying(false);
    holdsOnFor = 8;
    flightGoal = null;
    setXRot(0);
    if (level().isClientSide) {
      tellServer(Signal.LAND);
      return;
    }
    triggerAnim("main", "land");
    playSound(ModSounds.HEAVY_STEP.get(), 1.5F * size(), 0.8F);
    dust(16);
  }

  private boolean isOverGround() {
    AABB feet = getBoundingBox().move(0, -0.2, 0);
    return isInWater() || !level().noCollision(this, feet);
  }

  private void dust(int count) {
    if (!(level() instanceof ServerLevel level)) return;
    level.sendParticles(
      ModParticles.get("slam_dust"),
      getX(),
      getY() + 0.1,
      getZ(),
      count,
      getBbWidth() * 0.6,
      0.1,
      getBbWidth() * 0.6,
      0.08
    );
  }

  @Override
  public boolean causeFallDamage(
    float distance,
    float factor,
    DamageSource how
  ) {
    if (kind().flies()) return false;
    return super.causeFallDamage(distance, factor * 0.5F, how);
  }

  @Override
  public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
    for (float side : new float[] { 90, -90, 180, 0 }) {
      Vec3 way = Vec3.directionFromRotation(0, getYRot() + side).scale(
        getBbWidth() / 2 + 0.6
      );
      BlockPos pos = BlockPos.containing(position().add(way));
      for (int up : new int[] { 0, 1, -1 }) {
        Vec3 spot = DismountHelper.findSafeDismountLocation(
          rider.getType(),
          level(),
          pos.above(up),
          false
        );
        if (spot != null) return spot;
      }
    }
    return position();
  }

  // ---- fighting ----

  public boolean isBusy() {
    return blow != null;
  }

  /** The rider pressed or let go of the attack key. */
  public void onAttackKey(boolean down) {
    if (down) strike(null);
  }

  /** Starts a blow. Without a target it hits whatever stands in front of it. */
  public boolean strike(@Nullable LivingEntity target) {
    if (
      blow != null || pause > 0 || isAsleep() || isDeadOrDying()
    ) return false;
    List<Blow> blows = kind().blows;
    boolean behind = target != null && !isAhead(target, 120);
    blow = blows
      .stream()
      .filter(option -> behind ? option.arc() == 360 : option.arc() < 360)
      .skip(random.nextInt(behind ? 1 : 2))
      .findFirst()
      .orElse(blows.getFirst());
    if (!behind && blows.getLast().arc() == 360 && random.nextInt(4) == 0) {
      blow = blows.getLast();
    }
    blowTick = -BLEND_TICKS;
    triggerAnim("main", blow.animation());
    return true;
  }

  /** How far its shortest blow goes. */
  double reach() {
    return (
      kind().blows.stream().mapToDouble(Blow::range).min().orElse(2) * size()
    );
  }

  /** Something better to do than to bite? Dragons breathe fire, for example. */
  protected boolean fight(LivingEntity target, double gap) {
    return false;
  }

  /** Too dizzy to bite for a while. */
  void rest(int ticks) {
    pause = ticks;
  }

  private void tickBlow() {
    if (pause > 0) pause--;
    if (blow == null) return;
    blowTick++;
    LivingEntity target = getTarget();
    if (blowTick < blow.hitTick() - 4 && target != null && !isVehicle()) {
      turnTo(target.position(), 10);
    }
    if (blowTick == blow.hitTick()) landBlow(blow);
    if (blowTick >= blow.length()) {
      blow = null;
      pause = isVehicle() ? 3 : 8 + random.nextInt(14);
    }
  }

  private void landBlow(Blow blow) {
    playSound(ModSounds.SWING_HEAVY.get(), 1, 1);
    double reach = blow.range() * size() + getBbWidth() / 2;
    for (LivingEntity target : level().getEntitiesOfClass(
      LivingEntity.class,
      getBoundingBox().inflate(reach, reach * 0.6, reach),
      this::canStrike
    )) {
      Vec3 way = target.position().subtract(position());
      if (
        way.horizontalDistance() > reach + target.getBbWidth() / 2 ||
        !isAhead(target, blow.arc())
      ) continue;
      hit(target, blow.power(), 0.5);
    }
  }

  protected boolean hit(LivingEntity target, float power, double knockback) {
    float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * power;
    if (!target.hurt(damageSources().mobAttack(this), damage)) return false;
    target.knockback(knockback, getX() - target.getX(), getZ() - target.getZ());
    if (target.isDeadOrDying()) addBond(1 + (int) (target.getMaxHealth() / 10));
    return true;
  }

  protected boolean isAhead(LivingEntity target, float arc) {
    Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
    if (arc >= 360 || way.length() < getBbWidth() / 2 + 0.6) return true;
    Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
    return ahead.dot(way.normalize()) >= Math.cos(Math.toRadians(arc / 2));
  }

  /** A tame one leaves friends alone, no matter how wild the fight is. */
  protected boolean canStrike(LivingEntity target) {
    if (
      target == this ||
      !target.isAlive() ||
      target.isSpectator() ||
      hasPassenger(target) ||
      !hasLineOfSight(target)
    ) return false;
    if (!isTame()) {
      return !(target instanceof Player player && player.isCreative());
    }
    return (
      target == getTarget() ||
      !(
        target instanceof Player ||
        target instanceof Npc ||
        target instanceof Townsfolk ||
        target instanceof TownGuard ||
        (target instanceof OwnableEntity pet && pet.getOwnerUUID() != null)
      )
    );
  }

  void turnTo(Vec3 spot, float maxTurn) {
    Vec3 way = spot.subtract(position());
    float wanted = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    setYRot(Mth.approachDegrees(getYRot(), wanted, maxTurn));
    yBodyRot = getYRot();
    yHeadRot = getYRot();
  }

  @Override
  public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
    return (
      !isOrderedToSit() &&
      !(target instanceof Npc || target instanceof TownGuard) &&
      !(target instanceof Player) &&
      !(
        target instanceof OwnableEntity pet &&
        pet.getOwnerUUID() != null &&
        pet.getOwnerUUID().equals(owner.getUUID())
      )
    );
  }

  // Your own arrows and swings don't hurt it, and walls don't choke it.
  @Override
  public boolean hurt(DamageSource source, float amount) {
    if (isTame()) {
      if (source.is(DamageTypes.IN_WALL)) return false;
      Entity who = source.getEntity();
      if (who != null && (who == getOwner() || hasPassenger(who))) return false;
    }
    return super.hurt(source, amount);
  }

  // ---- every tick ----

  // Asleep, or in the middle of a blow without a rider: the feet stand still.
  @Override
  protected boolean isImmobile() {
    return super.isImmobile() || isAsleep();
  }

  @Override
  public void tick() {
    super.tick();
    tickFlight();
    tickPace();
    if (level().isClientSide) tickLooks();
  }

  // The old position of the game is no help: a rider's packets change it too.
  private void tickPace() {
    Vec3 way = position().subtract(spot);
    spot = position();
    step = way.length() > 8 ? 0 : way.length();
    if (step == 0) way = Vec3.ZERO;
    pace = Mth.lerp(0.25, pace, way.horizontalDistance() * 20);
    climb = Mth.lerp(0.15, climb, way.y * 20);
  }

  @Override
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide || isDeadOrDying()) return;
    if (full > 0) full--;
    tickBlow();
    if (isTame() && tickCount % 40 == 0 && getTarget() == null) {
      heal(getMaxHealth() * 0.01F);
    }
    if (tickCount % 600 == 0 && isTame()) Stables.remember(this);
    if (getControllingPassenger() instanceof ServerPlayer rider) {
      tickRider(rider);
    }
  }

  private void tickRider(ServerPlayer rider) {
    ridden += step;
    if (ridden > BLOCKS_PER_BOND) {
      ridden = 0;
      addBond(1);
    }
    if (kind().swims() && tickCount % 20 == 0) {
      rider.addEffect(
        new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false)
      );
    }
  }

  @Override
  public void onRemovedFromLevel() {
    super.onRemovedFromLevel();
    if (
      !level().isClientSide &&
      isTame() &&
      getRemovalReason() != null &&
      getRemovalReason().shouldSave()
    ) Stables.remember(this);
  }

  // It never dies for good: it wakes up in the stable a while later.
  @Override
  public void die(DamageSource source) {
    super.die(source);
    if (level().isClientSide || !isDeadOrDying()) return;
    blow = null;
    setFlying(false);
    ejectPassengers();
    triggerAnim("main", "death");
    if (isTame()) Stables.fell(this);
  }

  @Override
  protected boolean shouldDropLoot() {
    return super.shouldDropLoot() && !isTame();
  }

  @Override
  protected void dropEquipment() {
    if (!isTame() && isSaddled()) spawnAtLocation(Items.SADDLE);
  }

  @Override
  protected void tickDeath() {
    if (++deathTime >= LIES_FOR && !level().isClientSide && !isRemoved()) {
      level().broadcastEntityEvent(this, (byte) 60);
      remove(Entity.RemovalReason.KILLED);
    }
  }

  @Override
  public boolean removeWhenFarAway(double distance) {
    return false;
  }

  @Override
  public boolean canBeLeashed() {
    return isTame() && !isFlying();
  }

  @Override
  public boolean canMate(Animal other) {
    return false;
  }

  @Nullable
  @Override
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
    return null;
  }

  // Wings, tails and antlers reach far out of the hit box.
  @Override
  public AABB getBoundingBoxForCulling() {
    return getBoundingBox().inflate(5 * size());
  }

  // ---- sounds ----

  @Override
  protected SoundEvent getAmbientSound() {
    return isAsleep() ? null : kind().ambient.get();
  }

  @Override
  public int getAmbientSoundInterval() {
    return 400;
  }

  @Override
  protected SoundEvent getHurtSound(DamageSource source) {
    return kind().hurt.get();
  }

  @Override
  protected SoundEvent getDeathSound() {
    return kind().hurt.get();
  }

  @Override
  public float getVoicePitch() {
    return kind().pitch * (0.9F + random.nextFloat() * 0.2F);
  }

  @Override
  protected void playStepSound(BlockPos pos, BlockState state) {
    playSound(
      kind() == MountKind.ROYAL_ELK
        ? SoundEvents.HORSE_STEP
        : SoundEvents.POLAR_BEAR_STEP,
      0.3F,
      0.9F
    );
  }

  // ---- looks ----

  protected double pace() {
    return pace;
  }

  // Positions arrive in small jumps, so everything here changes slowly.
  private void tickLooks() {
    double fits = kind().walkPace * size();
    if (isRunning()) fits = kind().runPace * size();
    double wanted = isGliding() || pace < 0.2 ? 1 : pace / fits;
    gait = Mth.lerp(0.1, gait, Mth.clamp(wanted, 0.6, 1.9));

    rollBefore = roll;
    tiltBefore = tilt;
    float turn = Mth.wrapDegrees(yBodyRot - yBodyRotO);
    roll = Mth.lerp(
      0.14F,
      roll,
      isGliding() ? Mth.clamp(turn * 8, -42, 42) : 0
    );
    tilt = Mth.lerp(0.2F, tilt, isGliding() ? getXRot() : 0);
    if (isFlying() && flaps() && tickCount % 24 == 0) {
      level().playLocalSound(
        this,
        ModSounds.FLAP.get(),
        SoundSource.NEUTRAL,
        0.5F * size(),
        kind() == MountKind.DRAGON ? 0.9F : 1.3F
      );
    }
  }

  private boolean isRunning() {
    return pace > (kind().walkPace + kind().runPace) * 0.45 * size();
  }

  /** How far it leans into a curve. */
  public float roll(float partialTick) {
    return Mth.lerp(partialTick, rollBefore, roll);
  }

  /** What the animation does with the body right now. Riders move along. */
  public void sway(float up, float tilt) {
    swayUp = up;
    swayTilt = tilt;
  }

  public float swayUp() {
    return swayUp;
  }

  public float swayTilt() {
    return swayTilt;
  }

  /** How far its nose points down. */
  public float tilt(float partialTick) {
    return Mth.lerp(partialTick, tiltBefore, tilt);
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    AnimationController<Mount> main = new AnimationController<>(
      this,
      "main",
      BLEND_TICKS,
      this::animate
    );
    for (Blow option : kind().blows) trigger(main, option.animation());
    for (String extra : List.of("eat", "roar", "stagger")) trigger(main, extra);
    if (kind().flies()) {
      trigger(main, "takeoff");
      trigger(main, "land");
    } else trigger(main, "jump");
    main.triggerableAnim(
      "death",
      RawAnimation.begin().thenPlayAndHold("death")
    );
    main.setAnimationSpeedHandler(mount ->
      mount.isDeadOrDying() || main.isPlayingTriggeredAnimation()
        ? 1.0
        : mount.gait
    );
    // The marks in the animation files are only notes.
    main.setCustomInstructionKeyframeHandler(mark -> {});
    controllers.add(main);
  }

  private static void trigger(
    AnimationController<Mount> controller,
    String name
  ) {
    controller.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
  }

  private PlayState animate(AnimationState<Mount> state) {
    if (isDeadOrDying()) {
      return state.setAndContinue(
        RawAnimation.begin().thenPlayAndHold("death")
      );
    }
    return state.setAndContinue(RawAnimation.begin().thenLoop(pose()));
  }

  /** What it does when nothing special is going on. */
  private String pose() {
    if (isAsleep()) return "sleep";
    if (isInSittingPose()) return "sit";
    if (isFlying()) {
      if (pace < 3) return "hover";
      if (climb < -6 && kind().dives) return "dive";
      return climb < -2 || (climb < 1.5 && !flaps()) ? "glide" : "fly";
    }
    if (isGliding()) {
      return pace > 9 ? "swim_fast" : pace > 1 ? "swim" : "swim_idle";
    }
    if (pace < 0.2) return "idle";
    return isRunning() && !kind().swims() ? "run" : "walk";
  }

  // On level flight they rest their wings now and then.
  private boolean flaps() {
    return tickCount % 200 < 110 || pace < 3 || climb > 1.5;
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
