package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.skill.Heroes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A ghost that fights for whoever called it and fades away after a while. */
public class SpiritWolf extends Wolf implements GeoEntity {

  public static final int LIFETIME = 800;
  private static final double HELP_RANGE = 14;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  public SpiritWolf(EntityType<? extends SpiritWolf> type, Level level) {
    super(type, level);
  }

  /** One on each side. They grow with the level of their hero. */
  public static void call(ServerPlayer hero) {
    ServerLevel level = hero.serverLevel();
    // The old pack makes way for the new one.
    level
      .getEntitiesOfClass(
        SpiritWolf.class,
        hero.getBoundingBox().inflate(64),
        wolf -> wolf.isOwnedBy(hero)
      )
      .forEach(SpiritWolf::fade);
    for (int side = -90; side <= 90; side += 180) {
      SpiritWolf wolf = new SpiritWolf(ModEntities.SPIRIT_WOLF.get(), level);
      Vec3 way = Vec3.directionFromRotation(0, hero.getYRot() + side);
      wolf.moveTo(hero.position().add(way.scale(1.8)), hero.getYRot(), 0);
      if (!level.noCollision(wolf)) wolf.setPos(hero.position());
      wolf.follow(hero);
      level.addFreshEntity(wolf);
      wolf.wisps();
    }
  }

  private void follow(ServerPlayer hero) {
    int strength = Heroes.of(hero).level();
    setTame(true, false);
    setOwnerUUID(hero.getUUID());
    getAttribute(Attributes.MAX_HEALTH).setBaseValue(30 + strength * 1.2);
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5 + strength * 0.2);
    getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34);
    setHealth(getMaxHealth());
  }

  @Override
  protected void registerGoals() {
    goalSelector.addGoal(0, new FloatGoal(this));
    goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4F));
    goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
    goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.2, 7, 2));
    goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
    targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    targetSelector.addGoal(
      3,
      new NearestAttackableTargetGoal<>(
        this,
        Mob.class,
        5,
        true,
        false,
        enemy -> enemy instanceof Enemy && isNearOwner(enemy)
      )
    );
  }

  // They keep close to their hero and let sleeping bosses lie.
  private boolean isNearOwner(LivingEntity enemy) {
    return (
      getOwner() != null &&
      getOwner().distanceTo(enemy) < HELP_RANGE &&
      !(enemy instanceof RealmMob mob && mob.isDormant())
    );
  }

  @Override
  public void tick() {
    super.tick();
    if (level().isClientSide) return;
    LivingEntity owner = getOwner();
    if (tickCount > LIFETIME || owner == null || !owner.isAlive()) fade();
  }

  private void fade() {
    wisps();
    discard();
  }

  private void wisps() {
    if (!(level() instanceof ServerLevel level)) return;
    level.sendParticles(
      ModParticles.of(Realm.TIDE, "wisp"),
      getX(),
      getY(0.5),
      getZ(),
      24,
      0.4,
      0.4,
      0.4,
      0.03
    );
  }

  @Override
  public boolean doHurtTarget(Entity target) {
    triggerAnim("main", "attack_bite");
    return super.doHurtTarget(target);
  }

  @Override
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    return InteractionResult.PASS;
  }

  @Override
  public boolean isFood(ItemStack stack) {
    return false;
  }

  @Override
  public boolean canBeLeashed() {
    return false;
  }

  @Override
  protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {}

  // ---- animation ----

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    AnimationController<SpiritWolf> main = new AnimationController<>(
      this,
      "main",
      4,
      state ->
        state.setAndContinue(
          RawAnimation.begin().thenLoop(
            walkAnimation.speed() > 0.7F
              ? "run"
              : walkAnimation.speed() > 0.1F
                ? "walk"
                : "idle"
          )
        )
    );
    main.triggerableAnim(
      "attack_bite",
      RawAnimation.begin().thenPlay("attack_bite")
    );
    main.setCustomInstructionKeyframeHandler(mark -> {});
    controllers.add(main);
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
