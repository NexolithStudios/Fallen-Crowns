package com.nexolith.fallencrowns.magic;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.magic.Spell.Kind;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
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

/** Every spell in the world, for players and for bosses. */
public class SpellEntity extends Entity implements GeoEntity {

  private static final int START = 0;
  private static final int MIDDLE = 1;
  private static final int END = 2;

  private static final EntityDataAccessor<Integer> SPELL =
    SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> REALM =
    SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Integer> PHASE =
    SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Float> SIZE =
    SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.FLOAT);

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final Set<Integer> alreadyHit = new HashSet<>();

  @Nullable
  private LivingEntity owner;

  @Nullable
  private LivingEntity held;

  @Nullable
  private Vec3 exit;

  // The server never uses negative numbers, so these can't get mixed up.
  private static int nextPropId = -1000;

  private int propTicks;
  private double floor; // where a meteor comes down
  private float damage;
  private float longer = 1; // how long its effects last
  private int phaseAge;

  public SpellEntity(EntityType<? extends SpellEntity> type, Level level) {
    super(type, level);
    noPhysics = true;
    setNoGravity(true);
  }

  /** A bolt that flies from the caster's eyes. */
  public static SpellEntity shoot(
    Spell spell,
    Realm realm,
    LivingEntity owner,
    Vec3 direction,
    float damage
  ) {
    Vec3 way = direction.normalize();
    Vec3 from = owner
      .getEyePosition()
      .add(way.scale(owner.getBbWidth() * 0.5 + 0.4))
      .subtract(0, 0.35, 0);
    return shootFrom(spell, realm, owner, from, way, damage);
  }

  public static SpellEntity shootFrom(
    Spell spell,
    Realm realm,
    LivingEntity owner,
    Vec3 from,
    Vec3 direction,
    float damage
  ) {
    Vec3 way = direction.normalize();
    SpellEntity bolt = create(owner.level(), spell, realm, owner, from, damage);
    bolt.setDeltaMovement(way.scale(spell.reach));
    bolt.setYRot((float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG));
    bolt.setXRot((float) (-Math.asin(way.y) * Mth.RAD_TO_DEG));
    bolt.spawn();
    return bolt;
  }

  /** A spell that happens at a spot. */
  public static SpellEntity place(
    Level level,
    Spell spell,
    Realm realm,
    @Nullable LivingEntity owner,
    Vec3 at,
    float damage
  ) {
    SpellEntity effect = create(level, spell, realm, owner, at, damage);
    effect.floor = at.y;
    if (spell.kind == Kind.METEOR) effect.setPos(at.add(0, 18, 0));
    if (spell.kind == Kind.CLOUD) effect.setPos(at.add(0, 5, 0));
    effect.spawn();
    return effect;
  }

  /** Only looks, no damage. */
  public static void show(Spell spell, Realm realm, Entity from, Vec3 at) {
    SpellEntity effect = create(
      from.level(),
      spell,
      realm,
      from instanceof LivingEntity living ? living : null,
      at,
      0
    );
    effect.spawn();
  }

  /** Below zero, so they never meet the numbers of real entities. */
  public static int nextPropId() {
    return nextPropId--;
  }

  /** For cutscenes: only looks, only on one client, for so many ticks. */
  public static SpellEntity prop(
    Level level,
    Spell spell,
    @Nullable Realm realm,
    Vec3 at,
    float yaw,
    float size,
    int ticks
  ) {
    SpellEntity prop = create(
      level,
      spell,
      realm == null ? Realm.HOLD : realm,
      null,
      at,
      0
    );
    prop.setYRot(yaw);
    prop.yRotO = yaw;
    prop.setId(nextPropId());
    prop.entityData.set(SIZE, size);
    prop.propTicks = ticks;
    prop.noCulling = true;
    prop.refreshDimensions();
    prop.entityData.set(PHASE, prop.firstPhase());
    return prop;
  }

  /** Two linked gates. Walking into one comes out of the other. */
  public static void openRift(LivingEntity owner, Vec3 from, Vec3 to) {
    Level level = owner.level();
    SpellEntity near = create(
      level,
      Spell.RIFT_GATE,
      Realm.VOID,
      owner,
      from,
      0
    );
    SpellEntity far = create(level, Spell.RIFT_GATE, Realm.VOID, owner, to, 0);
    near.exit = to;
    far.exit = from;
    near.spawn();
    far.spawn();
  }

  private static SpellEntity create(
    Level level,
    Spell spell,
    Realm realm,
    @Nullable LivingEntity owner,
    Vec3 at,
    float damage
  ) {
    SpellEntity effect = new SpellEntity(ModEntities.SPELL.get(), level);
    effect.entityData.set(SPELL, spell.ordinal());
    effect.entityData.set(
      REALM,
      (spell.realm == null ? realm : spell.realm).ordinal()
    );
    effect.owner = owner;
    effect.damage = damage;
    effect.setPos(at);
    if (owner != null) effect.setYRot(owner.getYRot());
    if (owner instanceof ServerPlayer player) effect.learnFrom(player);
    return effect;
  }

  private void learnFrom(ServerPlayer caster) {
    longer += Heroes.percent(caster, Skill.LINGERING);
    if (damage > 0 && spell().kind != Kind.BOLT) {
      entityData.set(SIZE, 1 + Heroes.percent(caster, Skill.WIDE_MAGIC));
    }
  }

  private void spawn() {
    refreshDimensions();
    entityData.set(PHASE, firstPhase());
    level().addFreshEntity(this);
    if (spell().kind != Kind.VISUAL) playSound(castSound(), 1, 1);
  }

  private int firstPhase() {
    Spell spell = spell();
    if (spell.startTicks > 0) return START;
    return spell.middleTicks > 0 ? MIDDLE : END;
  }

  public Spell spell() {
    return Spell.values()[entityData.get(SPELL)];
  }

  public float size() {
    return entityData.get(SIZE);
  }

  private float reach() {
    return spell().reach * size();
  }

  public Realm realm() {
    return Realm.byIndex(entityData.get(REALM));
  }

  /** The name of its texture. Shared spells have one per realm. */
  public String texture() {
    Spell spell = spell();
    return spell.realm == null ? spell.id + "_" + realm().id : spell.id;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    builder.define(SPELL, 0);
    builder.define(REALM, 0);
    builder.define(PHASE, START);
    builder.define(SIZE, 1F);
  }

  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (SPELL.equals(key)) refreshDimensions();
  }

  @Override
  public EntityDimensions getDimensions(Pose pose) {
    return EntityDimensions.fixed(spell().width(), spell().height());
  }

  @Override
  public void tick() {
    super.tick();
    int phase = entityData.get(PHASE);
    if (phase != END) move();
    if (level() instanceof ServerLevel level) {
      serverTick(level, phase);
      return;
    }
    if (propTicks > 0) propTick(phase);
    if (phase != END && random.nextInt(2) == 0) {
      level().addParticle(
        ModParticles.of(realm(), spell().kind == Kind.BOLT ? "wisp" : "spark"),
        getRandomX(0.7),
        getRandomY(),
        getRandomZ(0.7),
        0,
        0.02,
        0
      );
    }
  }

  // Nobody else tells a prop when to end.
  private void propTick(int phase) {
    Spell spell = spell();
    phaseAge++;
    if (phase == END) {
      if (phaseAge >= spell.endTicks) discard();
    } else if (tickCount >= propTicks - spell.endTicks) {
      setPhase(END);
    } else if (phase == START && phaseAge >= spell.startTicks) {
      setPhase(spell.middleTicks > 0 ? MIDDLE : END);
    }
  }

  private void move() {
    Vec3 motion = getDeltaMovement();
    if (motion.lengthSqr() > 0) setPos(position().add(motion));
  }

  private void serverTick(ServerLevel level, int phase) {
    // Without its owner it couldn't tell friends from enemies anymore.
    if (owner != null && (owner.isRemoved() || owner.level() != level)) {
      discard();
      return;
    }
    Spell spell = spell();
    phaseAge++;
    switch (spell.kind) {
      case BOLT -> bolt();
      case BURST -> {
        if (phase == END && phaseAge == 2) burst(reach(), damage, 0.35);
      }
      case FIELD -> field(phase);
      case METEOR -> meteor(phase);
      case WAVE -> wave(phase);
      case SLAMMER -> slammer(phase);
      case TOMB -> tomb(phase);
      case BLOOM -> bloom(phase);
      case VORTEX -> vortex(phase);
      case CLOUD -> cloud(level, phase);
      case RIFT -> rift(phase);
      case BULWARK -> bulwark(phase);
      case VISUAL -> {
      }
    }
    phase = entityData.get(PHASE);
    int length =
      phase == START
        ? spell.startTicks
        : phase == MIDDLE
          ? spell.middleTicks
          : spell.endTicks;
    if (phaseAge < length) return;
    if (phase == END) discard();
    else setPhase(phase == START && spell.middleTicks > 0 ? MIDDLE : END);
  }

  private void setPhase(int phase) {
    entityData.set(PHASE, phase);
    phaseAge = 0;
  }

  // ---- what each kind does ----

  private void bolt() {
    if (entityData.get(PHASE) == END) {
      if (spell() == Spell.VOID_ORB && phaseAge < 8) pull(5, 0.25);
      if (spell() == Spell.VOID_ORB && phaseAge == 8) burst(3, damage, 0.4);
      return;
    }
    Vec3 to = position().add(0, getBbHeight() / 2, 0);
    Vec3 from = to.subtract(getDeltaMovement());
    HitResult wall = level().clip(
      new ClipContext(
        from,
        to,
        ClipContext.Block.COLLIDER,
        ClipContext.Fluid.NONE,
        this
      )
    );
    EntityHitResult hit = ProjectileUtil.getEntityHitResult(
      level(),
      this,
      from,
      wall.getLocation(),
      getBoundingBox().expandTowards(getDeltaMovement().scale(-1)).inflate(0.6),
      target -> canHarm(target) && !alreadyHit.contains(target.getId())
    );
    if (hit != null && hit.getEntity() instanceof LivingEntity target) {
      alreadyHit.add(target.getId());
      boolean landed = harm(target, damage);
      if (landed) realm().strike(target, 1, longer);
      if (!spell().pierces()) {
        land(target.getBoundingBox().getCenter());
        return;
      }
    }
    if (wall.getType() != HitResult.Type.MISS) land(wall.getLocation());
  }

  private void land(Vec3 at) {
    setPos(at.x, at.y - getBbHeight() / 2, at.z);
    setDeltaMovement(Vec3.ZERO);
    setPhase(END);
    sparks(12, 0.3);
    playSound(landSound(), 1, 1.1F);
  }

  private void burst(float radius, float amount, double lift) {
    for (LivingEntity target : around(radius)) {
      if (!harm(target, amount)) continue;
      realm().strike(target, 2, longer);
      target.push(0, lift, 0);
      target.hurtMarked = true;
    }
    sparks(40, radius * 0.5);
    playSound(landSound(), 1.4F, 0.8F);
  }

  private void field(int phase) {
    if (phase != MIDDLE || phaseAge % 10 != 1) return;
    for (LivingEntity target : around(reach())) {
      if (harm(target, damage)) realm().strike(target, 1, longer);
    }
    sparks(10, reach() * 0.5);
  }

  private void meteor(int phase) {
    if (phase == END) return;
    // Roofs don't stop it, or it would never reach anybody inside.
    setDeltaMovement(0, -0.9, 0);
    if (getY() > floor + 0.9) return;
    setPos(getX(), floor, getZ());
    setDeltaMovement(Vec3.ZERO);
    setPhase(END);
    burst(reach(), damage, 0.5);
  }

  private void wave(int phase) {
    if (phase == START || phase == END) {
      setDeltaMovement(Vec3.ZERO);
      return;
    }
    Vec3 way = Vec3.directionFromRotation(0, getYRot()).scale(0.42);
    setDeltaMovement(way);
    for (LivingEntity target : around(reach())) {
      target.push(way.x * 0.7, 0.05, way.z * 0.7);
      target.hurtMarked = true;
      if (alreadyHit.add(target.getId()) && harm(target, damage)) {
        realm().strike(target, 2, longer);
      }
    }
    sparks(4, 1);
  }

  private void slammer(int phase) {
    if (phase != MIDDLE) return;
    int length = spell() == Spell.ABYSS_TENTACLE ? 26 : 24;
    int hit = spell() == Spell.ABYSS_TENTACLE ? 15 : 13;
    int beat = phaseAge % length;
    if (beat == 1) {
      around(reach() + 1)
        .stream()
        .findFirst()
        .ifPresent(target -> {
          Vec3 way = target.position().subtract(position());
          setYRot((float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG));
        });
    }
    if (beat == hit) burst(reach(), damage, 0.3);
  }

  private void tomb(int phase) {
    if (phase == START && phaseAge == spell().startTicks / 2) {
      List<LivingEntity> caught = around(reach());
      if (spell() == Spell.ICE_TOMB && !caught.isEmpty()) {
        held = caught.getFirst();
        setPos(held.position());
      }
      int ticks = spell().startTicks + spell().middleTicks;
      for (LivingEntity target : caught) {
        target.addEffect(new MobEffectInstance(ModEffects.ROOTED, ticks));
        realm().strike(target, 1, longer);
      }
    }
    if (phase == MIDDLE && phaseAge % 20 == 0 && spell() == Spell.ROOT_SNARE) {
      for (LivingEntity target : around(reach())) {
        harm(target, damage * 0.3F);
      }
    }
    if (phase == END && phaseAge == 1) burst(reach(), damage, 0.1);
  }

  private void bloom(int phase) {
    if (phase != MIDDLE || phaseAge % 20 != 1) return;
    float radius = reach();
    level()
      .getEntitiesOfClass(
        LivingEntity.class,
        getBoundingBox().inflate(radius, 2, radius),
        this::isFriend
      )
      .forEach(friend -> friend.heal(1.5F));
    sparks(12, radius * 0.5);
  }

  private void vortex(int phase) {
    if (phase != MIDDLE) return;
    pull(reach(), 0.09);
    if (phaseAge % 10 == 0) {
      for (LivingEntity target : around(2.2F)) {
        if (harm(target, damage)) realm().strike(target, 1, longer);
      }
    }
    sparks(4, 1.5);
  }

  private void cloud(ServerLevel level, int phase) {
    if (phase != MIDDLE || phaseAge % 40 != 14) return;
    List<LivingEntity> below = level.getEntitiesOfClass(
      LivingEntity.class,
      getBoundingBox().inflate(reach(), 1, reach()).expandTowards(0, -9, 0),
      this::canHarm
    );
    if (below.isEmpty()) return;
    LivingEntity target = below.get(random.nextInt(below.size()));
    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
    if (bolt != null) {
      bolt.moveTo(target.position());
      bolt.setVisualOnly(true);
      level.addFreshEntity(bolt);
    }
    if (harm(target, damage)) realm().strike(target, 2, longer);
  }

  private void rift(int phase) {
    if (phase != MIDDLE || exit == null) return;
    for (Entity traveler : level().getEntities(
      this,
      getBoundingBox().inflate(0.2),
      entity -> entity instanceof LivingEntity && !entity.isOnPortalCooldown()
    )) {
      if (traveler instanceof RealmMob mob && mob.kind().isBoss()) continue;
      traveler.setPortalCooldown(40);
      traveler.teleportTo(exit.x, exit.y, exit.z);
      traveler.resetFallDistance();
      playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 0.8F);
    }
  }

  private void bulwark(int phase) {
    if (owner == null) {
      if (phase != END) setPhase(END);
      return;
    }
    setPos(owner.position());
    if (phase == END || phaseAge % 10 != 0) return;
    owner.addEffect(
      new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 1, true, false)
    );
    owner.addEffect(
      new MobEffectInstance(ModEffects.WARDED, 20, 0, true, false)
    );
  }

  // ---- helpers ----

  private List<LivingEntity> around(float radius) {
    Vec3 center = position();
    return level().getEntitiesOfClass(
      LivingEntity.class,
      getBoundingBox().inflate(radius, 1.5, radius),
      target ->
        canHarm(target) &&
        target.position().subtract(center).horizontalDistance() <=
          radius + target.getBbWidth() / 2
    );
  }

  private void pull(float radius, double strength) {
    for (LivingEntity target : around(radius)) {
      Vec3 way = position().subtract(target.position());
      if (way.horizontalDistance() < 0.8) continue;
      target.push(way.normalize().scale(strength).multiply(1, 0.3, 1));
      target.hurtMarked = true;
    }
  }

  private boolean harm(LivingEntity target, float amount) {
    if (amount <= 0) return false;
    if (target.hasEffect(ModEffects.WARDED)) amount *= 0.5F;
    DamageSource source = damageSources().mobProjectile(this, owner);
    target.invulnerableTime = 0;
    return target.hurt(source, amount);
  }

  /** Players don't hurt friends, realm creatures don't hurt each other. */
  private boolean canHarm(Entity target) {
    if (
      !(target instanceof LivingEntity) ||
      target instanceof ArmorStand ||
      !target.isAlive() ||
      target.isSpectator() ||
      target == owner
    ) return false;
    if (owner instanceof RealmMob) return !(target instanceof Enemy);
    if (owner == null) return true;
    if (owner.isAlliedTo(target)) return false;
    if (
      owner instanceof Player player &&
      target instanceof Player other &&
      !player.canHarmPlayer(other)
    ) return false;
    return !(target instanceof OwnableEntity pet && pet.getOwner() == owner);
  }

  private boolean isFriend(LivingEntity target) {
    if (owner instanceof RealmMob) return target instanceof RealmMob;
    return (
      target == owner ||
      (target instanceof Player && !(owner instanceof Enemy)) ||
      (target instanceof OwnableEntity pet && pet.getOwner() == owner)
    );
  }

  private void sparks(int count, double spread) {
    if (!(level() instanceof ServerLevel level)) return;
    level.sendParticles(
      ModParticles.of(realm(), "spark"),
      getX(),
      getY() + 0.4,
      getZ(),
      count,
      spread,
      0.3,
      spread,
      0.06
    );
  }

  /** The floor below a spot, at most eight blocks down. */
  public static Vec3 ground(Level level, Vec3 from) {
    BlockPos.MutableBlockPos at = BlockPos.containing(from).mutable();
    for (int i = 0; i < 8; i++) {
      BlockPos below = at.below();
      if (
        !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
      ) break;
      at.move(0, -1, 0);
    }
    return new Vec3(from.x, at.getY(), from.z);
  }

  private SoundEvent castSound() {
    return switch (realm()) {
      case HOLD -> SoundEvents.ILLUSIONER_CAST_SPELL;
      case EMBER -> SoundEvents.BLAZE_SHOOT;
      case TIDE -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
      case FROST -> SoundEvents.PLAYER_HURT_FREEZE;
      case BRIAR -> SoundEvents.AZALEA_LEAVES_BREAK;
      case SUN -> SoundEvents.FIRECHARGE_USE;
      case STORM -> SoundEvents.TRIDENT_RIPTIDE_1.value();
      case VOID -> SoundEvents.ENDERMAN_TELEPORT;
    };
  }

  private SoundEvent landSound() {
    return switch (realm()) {
      case HOLD -> SoundEvents.ANVIL_LAND;
      case EMBER, SUN -> SoundEvents.GENERIC_EXPLODE.value();
      case TIDE -> SoundEvents.GENERIC_SPLASH;
      case FROST -> SoundEvents.GLASS_BREAK;
      case BRIAR -> SoundEvents.CROP_BREAK;
      case STORM -> SoundEvents.LIGHTNING_BOLT_IMPACT;
      case VOID -> SoundEvents.WARDEN_SONIC_BOOM;
    };
  }

  @Override
  public SoundSource getSoundSource() {
    return owner instanceof Enemy ? SoundSource.HOSTILE : SoundSource.PLAYERS;
  }

  @Override
  public boolean isPickable() {
    return false;
  }

  @Override
  public boolean shouldBeSaved() {
    return false;
  }

  @Override
  protected void readAdditionalSaveData(CompoundTag tag) {}

  @Override
  protected void addAdditionalSaveData(CompoundTag tag) {}

  // Most spells look a lot bigger than their hit box.
  @Override
  public AABB getBoundingBoxForCulling() {
    return getBoundingBox().inflate(6);
  }

  // ---- animation ----

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    // The marks in the animation files are only notes.
    controllers.add(
      new AnimationController<>(
        this,
        "spell",
        0,
        this::animate
      ).setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  private PlayState animate(AnimationState<SpellEntity> state) {
    Spell spell = spell();
    RawAnimation animation = RawAnimation.begin();
    switch (entityData.get(PHASE)) {
      case START -> animation = animation.thenPlayAndHold(spell.start);
      case MIDDLE -> animation =
        spell == Spell.SUNBEAM
          ? animation.thenPlay("strike").thenLoop(spell.middle)
          : animation.thenLoop(spell.middle);
      default -> animation = animation.thenPlayAndHold(spell.end);
    }
    return state.setAndContinue(animation);
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
