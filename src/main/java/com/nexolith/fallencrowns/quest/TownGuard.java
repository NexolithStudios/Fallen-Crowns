package com.nexolith.fallencrowns.quest;

import com.nexolith.fallencrowns.sound.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Walks its rounds through the town and fights whatever sneaks in. */
public class TownGuard extends PathfinderMob implements GeoEntity {

  private static final int ROUND = 28;
  private static final int HIT_TICK = 8; // when the halberd arrives
  private static final int LIES_FOR = 46;
  private static final double REACH = 3.6;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  @Nullable
  private BlockPos home;

  @Nullable
  private LivingEntity victim;

  private int hitIn;

  public TownGuard(EntityType<? extends TownGuard> type, Level level) {
    super(type, level);
    setPersistenceRequired();
  }

  public static AttributeSupplier.Builder attributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 50)
      .add(Attributes.ARMOR, 10)
      .add(Attributes.ATTACK_DAMAGE, 5)
      .add(Attributes.MOVEMENT_SPEED, 0.3)
      .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
      .add(Attributes.FOLLOW_RANGE, 28);
  }

  @Override
  protected void registerGoals() {
    goalSelector.addGoal(0, new FloatGoal(this));
    goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
    goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.8));
    goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
    goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
    goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    targetSelector.addGoal(
      2,
      new NearestAttackableTargetGoal<>(
        this,
        Mob.class,
        5,
        true,
        false,
        mob -> mob instanceof Enemy && !(mob instanceof Creeper)
      )
    );
  }

  public void setHome(BlockPos home) {
    this.home = home;
  }

  @Override
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide) return;
    if (home == null) home = blockPosition();
    if (tickCount % 100 == 1) restrictTo(home, ROUND);
    if (tickCount % 40 == 0 && getTarget() == null) heal(1);
    if (hitIn > 0 && --hitIn == 0) strike();
  }

  // The swing comes first, the blow lands when the halberd gets there.
  @Override
  public boolean doHurtTarget(Entity target) {
    if (hitIn > 0 || !(target instanceof LivingEntity living)) return false;
    victim = living;
    hitIn = HIT_TICK;
    triggerAnim(
      "main",
      random.nextInt(3) == 0 ? "attack_slash" : "attack_thrust"
    );
    playSound(ModSounds.SWING.get(), 0.8F, 0.9F);
    return true;
  }

  private void strike() {
    if (victim != null && victim.isAlive() && distanceTo(victim) < REACH) {
      super.doHurtTarget(victim);
    }
    victim = null;
  }

  @Override
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    if (hand == InteractionHand.OFF_HAND || !isAlive()) {
      return super.mobInteract(player, hand);
    }
    if (!level().isClientSide && getTarget() == null) {
      getNavigation().stop();
      getLookControl().setLookAt(player);
      triggerAnim("main", "salute");
      playSound(SoundEvents.VILLAGER_YES, 1, 0.8F);
    }
    return InteractionResult.sidedSuccess(level().isClientSide);
  }

  // A stray swing in a fight must not turn the town against you.
  @Override
  public boolean isInvulnerableTo(DamageSource source) {
    return (
      super.isInvulnerableTo(source) ||
      (source.getEntity() instanceof Player &&
        !source.isCreativePlayer() &&
        !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
    );
  }

  @Override
  public boolean removeWhenFarAway(double distance) {
    return false;
  }

  @Override
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.VILLAGER_HURT;
  }

  @Override
  protected SoundEvent getDeathSound() {
    return SoundEvents.VILLAGER_DEATH;
  }

  @Override
  public float getVoicePitch() {
    return 0.8F;
  }

  @Override
  public void die(DamageSource source) {
    super.die(source);
    triggerAnim("main", "death");
  }

  @Override
  protected void tickDeath() {
    if (++deathTime >= LIES_FOR && !level().isClientSide && !isRemoved()) {
      level().broadcastEntityEvent(this, (byte) 60);
      remove(Entity.RemovalReason.KILLED);
    }
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    if (home != null) tag.putLong("Home", home.asLong());
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    AnimationController<TownGuard> main = new AnimationController<>(
      this,
      "main",
      5,
      this::animate
    );
    for (String name : new String[] {
      "attack_thrust",
      "attack_slash",
      "salute",
    }) {
      main.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
    }
    main.triggerableAnim(
      "death",
      RawAnimation.begin().thenPlayAndHold("death")
    );
    // The marks in the animation files are only notes.
    main.setCustomInstructionKeyframeHandler(mark -> {});
    controllers.add(main);
  }

  private PlayState animate(AnimationState<TownGuard> state) {
    if (isDeadOrDying()) {
      return state.setAndContinue(
        RawAnimation.begin().thenPlayAndHold("death")
      );
    }
    float speed = walkAnimation.speed();
    return state.setAndContinue(
      RawAnimation.begin().thenLoop(
        speed > 0.75F ? "run" : speed > 0.1F ? "walk" : "idle"
      )
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
