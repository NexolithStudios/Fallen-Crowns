package com.nexolith.fallencrowns.mount;

import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Tales;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/** Hatches from an egg, grows up, flies and breathes the magic of its realm. */
public class Dragon extends Mount {

  /** Ticks until it leaves the nest, and until it can carry you. */
  public static final int YOUNG_AT = 24000;
  public static final int ADULT_AT = 60000;

  private static final int GROWS_EVERY = 100;
  private static final int MEAL_GROWTH = 1200;
  private static final int TAP_TICKS = 5;
  private static final int BREATH_EVERY = 4;
  private static final int BREATH_SOUND = 34; // ticks until the next gust
  private static final float BREATH_COST = 1 / 90F;
  private static final float BREATH_BACK = 1 / 260F;
  private static final double AIMS_BEHIND = 0.09; // run, and it misses you

  private static final EntityDataAccessor<Integer> BREED =
    SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> GROWN =
    SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Float> BREATH =
    SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Boolean> BREATHING =
    SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Vector3f> AIM =
    SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.VECTOR3);
  private static final EntityDataAccessor<Boolean> ASLEEP =
    SynchedEntityData.defineId(Dragon.class, EntityDataSerializers.BOOLEAN);

  /** What a wild one thinks about. Tame ones think of their hero. */
  private final WildDragon wild = new WildDragon(this);

  @Nullable
  private ServerBossEvent bossBar;

  private int held;
  private int breathed;
  private int breathFor;
  private int nextBreath;

  @Nullable
  private Vec3 aimedAt;

  public Dragon(EntityType<? extends Dragon> type, Level level) {
    super(type, level);
    refreshDimensions(); // the first time its age was not known yet
    if (!level.isClientSide) {
      bossBar = new ServerBossEvent(
        getDisplayName(),
        BossEvent.BossBarColor.WHITE,
        BossEvent.BossBarOverlay.PROGRESS
      );
      bossBar.setVisible(false);
    }
  }

  public static AttributeSupplier.Builder attributes() {
    return Mount.attributes(MountKind.DRAGON).add(Attributes.ARMOR, 10);
  }

  /** A little one that knows only you. */
  public static Dragon hatch(
    ServerLevel level,
    DragonBreed breed,
    Vec3 pos,
    ServerPlayer hero
  ) {
    Dragon dragon = new Dragon(ModMounts.DRAGON.get(), level);
    dragon.entityData.set(BREED, breed.ordinal());
    dragon.entityData.set(GROWN, 0);
    dragon.growStronger();
    dragon.setHealth(dragon.getMaxHealth());
    dragon.moveTo(pos.x, pos.y, pos.z, hero.getYRot() + 180, 0);
    level.addFreshEntity(dragon);
    dragon.tame(hero);
    Stables.add(hero, dragon);
    return dragon;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    super.defineSynchedData(builder);
    builder.define(BREED, 0);
    builder.define(GROWN, ADULT_AT);
    builder.define(BREATH, 1F);
    builder.define(BREATHING, false);
    builder.define(AIM, new Vector3f(0, 0, 1));
    builder.define(ASLEEP, false);
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putString("Breed", breed().id);
    tag.putInt("Grown", grown());
    tag.putBoolean("Asleep", isAsleep());
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    for (DragonBreed breed : DragonBreed.values()) {
      if (breed.id.equals(tag.getString("Breed"))) {
        entityData.set(BREED, breed.ordinal());
      }
    }
    if (tag.contains("Grown")) entityData.set(GROWN, tag.getInt("Grown"));
    super.readAdditionalSaveData(tag);
    entityData.set(ASLEEP, tag.getBoolean("Asleep"));
    if (bossBar != null) bossBar.setName(getDisplayName());
  }

  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (GROWN.equals(key)) refreshDimensions();
  }

  // The ones without a nest: spawn eggs and commands.
  @Nullable
  @Override
  public SpawnGroupData finalizeSpawn(
    ServerLevelAccessor level,
    DifficultyInstance difficulty,
    MobSpawnType reason,
    @Nullable SpawnGroupData group
  ) {
    entityData.set(BREED, DragonBreed.at(level, blockPosition()).ordinal());
    growStronger();
    return super.finalizeSpawn(level, difficulty, reason, group);
  }

  // ---- what it is like ----

  public DragonBreed breed() {
    return DragonBreed.byIndex(entityData.get(BREED));
  }

  public int grown() {
    return entityData.get(GROWN);
  }

  public boolean isAdult() {
    return grown() >= ADULT_AT;
  }

  /** 1 is as big as the model. Grown up ones are bigger, little ones tiny. */
  @Override
  public float size() {
    return size(grown());
  }

  public static float size(int grown) {
    if (grown < YOUNG_AT) return Mth.lerp(
      grown / (float) YOUNG_AT,
      0.26F,
      0.5F
    );
    float young = (grown - YOUNG_AT) / (float) (ADULT_AT - YOUNG_AT);
    return Mth.lerp(Math.min(young, 1), 0.5F, 1.3F);
  }

  // The game asks for this before our own data exists.
  @Override
  public float getAgeScale() {
    return entityData == null ? 1 : size();
  }

  @Override
  protected double strength() {
    double grown = 0.25 + 0.75 * Math.min(1, grown() / (double) ADULT_AT);
    return isTame() ? grown : grown * (1.5 + breed().realm.tier() * 0.16);
  }

  @Override
  public boolean canCarry() {
    return isAdult();
  }

  @Override
  public boolean isAsleep() {
    return entityData.get(ASLEEP);
  }

  void setAsleep(boolean asleep) {
    entityData.set(ASLEEP, asleep);
  }

  public boolean isBreathing() {
    return entityData.get(BREATHING);
  }

  /** How much fire is left in it, from 0 to 1. */
  public float breath() {
    return entityData.get(BREATH);
  }

  @Override
  protected Component species() {
    String stage =
      grown() < YOUNG_AT ? "hatchling" : isAdult() ? "adult" : "young";
    return Component.translatable(
      "entity.fallencrowns.dragon." + (isWild() ? "wild" : stage),
      Component.translatable("dragon.fallencrowns." + breed().id)
    );
  }

  @Override
  public boolean fireImmune() {
    return breed() == DragonBreed.EMBER || super.fireImmune();
  }

  @Override
  public boolean canDrownInFluidType(FluidType fluid) {
    return breed() != DragonBreed.TIDE && super.canDrownInFluidType(fluid);
  }

  @Override
  public boolean canFreeze() {
    return breed() != DragonBreed.FROST && super.canFreeze();
  }

  @Override
  protected double strollSpeed() {
    return 0.9;
  }

  @Override
  protected boolean canBeFed(Player player) {
    return isTame() && super.canBeFed(player);
  }

  // Meat makes it grow a whole minute at once.
  @Override
  protected void onMeal() {
    if (!isAdult()) growBy(MEAL_GROWTH);
  }

  private void growBy(int ticks) {
    boolean carried = isAdult();
    entityData.set(GROWN, Math.min(ADULT_AT, grown() + ticks));
    growStronger();
    if (carried || !isAdult()) return;
    triggerAnim("main", "roar");
    playSound(kind().roar.get(), 2, 1.1F);
    if (getOwner() instanceof ServerPlayer hero) {
      hero.displayClientMessage(
        Component.translatable(
          "message.fallencrowns.mount.grown",
          getDisplayName()
        ),
        true
      );
      Heroes.award(hero, "dragon_grown");
    }
  }

  // ---- fire ----

  // A tap bites, holding the key down breathes.
  @Override
  public void onAttackKey(boolean down) {
    if (down) {
      held = 1;
      return;
    }
    if (held > 0 && held <= TAP_TICKS) strike(null);
    held = 0;
  }

  @Override
  protected boolean fight(LivingEntity target, double gap) {
    if (breathFor > 0) {
      getNavigation().stop();
      turnTo(target.position(), 5);
      return true;
    }
    boolean fits = gap > 3 && gap < breathRange() * 0.8;
    if (!fits || tickCount < nextBreath || breath() < 0.5F) return false;
    if (!isAhead(target, 40) || !hasLineOfSight(target)) {
      turnTo(target.position(), 9);
      return true;
    }
    breatheFor(36);
    return true;
  }

  void breatheFor(int ticks) {
    breathFor = ticks;
    nextBreath = tickCount + ticks + 90 + random.nextInt(80);
  }

  double breathRange() {
    return 5 + 8 * size();
  }

  /** Where the fire comes out. It hovers upright, and stretches to fly. */
  public Vec3 mouth() {
    double up = isFlying() ? Mth.clampedLerp(3, 1.3, (pace() - 2) / 5) : 1.75;
    float nose = isFlying() ? getXRot() : 0;
    float turn = Mth.clamp(Mth.wrapDegrees(yHeadRot - yBodyRot), -40, 40);
    Vec3 chest = Vec3.directionFromRotation(nose, yBodyRot).scale(1.7);
    Vec3 neck = Vec3.directionFromRotation(nose, yBodyRot + turn).scale(2.2);
    return position().add(chest.add(neck).add(0, up, 0).scale(size()));
  }

  /** Straight to where its rider or its own head looks. */
  public Vec3 aim() {
    LivingEntity rider = getControllingPassenger();
    if (rider != null) {
      float off = Mth.wrapDegrees(rider.getYRot() - yBodyRot);
      float yaw = yBodyRot + Mth.clamp(off, -50, 50);
      return Vec3.directionFromRotation(rider.getXRot() + 6, yaw);
    }
    return new Vec3(entityData.get(AIM));
  }

  // The head follows its target a bit too slowly.
  private void tickAim() {
    LivingEntity target = getTarget();
    if (target == null) {
      aimedAt = null;
      return;
    }
    Vec3 middle = target.getBoundingBox().getCenter();
    aimedAt =
      aimedAt == null || !isBreathing()
        ? middle
        : aimedAt.lerp(middle, AIMS_BEHIND);
    if (!isBreathing()) return;
    Vec3 aim = aimedAt.subtract(mouth()).normalize();
    entityData.set(AIM, aim.toVector3f());
  }

  private void tickBreath() {
    if (held > 0) held++;
    if (breathFor > 0) breathFor--;
    boolean wants = held > TAP_TICKS || breathFor > 0;
    boolean breathes =
      wants && !isBusy() && breath() > (isBreathing() ? BREATH_COST : 0.12F);
    if (breathes != isBreathing()) {
      entityData.set(BREATHING, breathes);
      breathed = 0;
    }
    if (breathes && breathed++ % BREATH_SOUND == 0) {
      playSound(ModSounds.BREATH.get(), 1, 1.05F);
    }
    float left = breath() + (breathes ? -BREATH_COST : BREATH_BACK);
    if (left != breath()) entityData.set(BREATH, Mth.clamp(left, 0, 1));
    if (breathes && tickCount % BREATH_EVERY == 0) burn();
  }

  private void burn() {
    Vec3 mouth = mouth();
    Vec3 aim = aim();
    double range = breathRange();
    for (LivingEntity target : level().getEntitiesOfClass(
      LivingEntity.class,
      getBoundingBox().inflate(range + 4 * size()),
      this::canStrike
    )) {
      Vec3 way = target.getBoundingBox().getCenter().subtract(mouth);
      double along = way.dot(aim);
      if (along < -2 || along > range) continue;
      double off = way.subtract(aim.scale(along)).length();
      if (off > 1.1 + along * 0.2 + target.getBbWidth() / 2) continue;
      target.invulnerableTime = 0;
      if (hit(target, isTame() ? 0.3F : 0.26F, 0.08)) {
        breed().realm.strike(target, 1);
      }
    }
  }

  // The flames are only a picture, so every client paints its own.
  private void paintBreath() {
    Vec3 mouth = mouth();
    Vec3 aim = aim();
    double speed = breathRange() * 0.1;
    Vec3 flight = getDeltaMovement().scale(1.25); // or it flies into its fire
    int count = 3 + (int) (7 * size());
    for (int i = 0; i < count; i++) {
      double wide = 0.09;
      Vec3 way = aim
        .add(
          random.nextGaussian() * wide,
          random.nextGaussian() * wide,
          random.nextGaussian() * wide
        )
        .scale(speed * (0.6 + random.nextDouble() * 0.6))
        .add(flight);
      Vec3 from = mouth.add(aim.scale(random.nextDouble() * 1.5));
      level().addParticle(
        ModParticles.of(breed().realm, i % 4 == 0 ? "spark" : "breath"),
        true,
        from.x,
        from.y,
        from.z,
        way.x,
        way.y,
        way.z
      );
    }
  }

  // ---- every tick ----

  @Override
  public void tick() {
    super.tick();
    if (level().isClientSide && isBreathing()) paintBreath();
  }

  @Override
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide || isDeadOrDying()) return;
    if (!isVehicle()) held = 0;
    tickBreath();
    tickAim();
    if (isTame()) {
      if (!isAdult() && tickCount % GROWS_EVERY == 0) growBy(GROWS_EVERY);
      return;
    }
    wild.tick();
    bossBar.setProgress(getHealth() / getMaxHealth());
    bossBar.setVisible(!isAsleep() && getTarget() != null);
  }

  /** Somebody touched its egg. */
  public void onEggTouched(LivingEntity thief) {
    if (!isTame()) wild.wake(thief);
  }

  @Override
  public boolean hurt(DamageSource source, float amount) {
    // Its own nest must not hurt it.
    if (isWild() && source.is(DamageTypes.IN_WALL)) return false;
    boolean hurt = super.hurt(source, amount);
    if (hurt && !level().isClientSide && isWild()) {
      wild.onHurt(source, amount);
    }
    return hurt;
  }

  @Override
  public void tame(Player player) {
    super.tame(player);
    setAsleep(false);
    growStronger();
  }

  @Override
  public void die(DamageSource source) {
    super.die(source);
    entityData.set(BREATHING, false);
    if (
      isWild() &&
      isDeadOrDying() &&
      getKillCredit() instanceof ServerPlayer hero
    ) {
      Heroes.award(hero, "dragon_slain");
      Tales.meet(hero, getType());
    }
  }

  @Override
  protected void dropCustomDeathLoot(
    ServerLevel level,
    DamageSource source,
    boolean byPlayer
  ) {
    super.dropCustomDeathLoot(level, source, byPlayer);
    if (isTame()) return;
    int scales = Math.round((7 + random.nextInt(6)) * size());
    spawnAtLocation(
      new ItemStack(ModItems.get(breed().id + "_dragon_scale"), scales)
    );
  }

  @Override
  public int getBaseExperienceReward() {
    return isTame() ? 0 : 120;
  }

  @Override
  public void startSeenByPlayer(ServerPlayer player) {
    super.startSeenByPlayer(player);
    if (isWild()) bossBar.addPlayer(player);
  }

  @Override
  public void stopSeenByPlayer(ServerPlayer player) {
    super.stopSeenByPlayer(player);
    bossBar.removePlayer(player);
  }

  // ---- looks ----

  @Override
  public float getVoicePitch() {
    return super.getVoicePitch() / Mth.lerp(size() / 1.3F, 0.5F, 1);
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    super.registerControllers(controllers);
    // Only moves the neck and the head, whatever the rest is doing.
    controllers.add(
      new AnimationController<>(this, "breath", BLEND_TICKS, state -> {
        if (!isBreathing()) return PlayState.STOP;
        return state.setAndContinue(
          RawAnimation.begin().thenLoop(isFlying() ? "breath_air" : "breath")
        );
      })
    );
  }
}
