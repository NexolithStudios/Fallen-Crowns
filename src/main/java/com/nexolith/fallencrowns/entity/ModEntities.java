package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.quest.TownGuard;
import com.nexolith.fallencrowns.quest.Townsfolk;
import com.nexolith.fallencrowns.world.land.Land;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

  public static final DeferredRegister<EntityType<?>> ENTITIES =
    DeferredRegister.create(Registries.ENTITY_TYPE, FallenCrowns.MOD_ID);

  public static final Map<
    String,
    DeferredHolder<EntityType<?>, EntityType<RealmMob>>
  > MOBS = new LinkedHashMap<>();

  public static final Map<
    String,
    DeferredHolder<EntityType<?>, EntityType<Townsfolk>>
  > TOWNSFOLK = new LinkedHashMap<>();

  static {
    for (MobKind kind : MobKinds.all()) {
      MOBS.put(kind.id, ENTITIES.register(kind.id, () -> build(kind)));
    }
    for (String role : List.of(
      "captain",
      "blacksmith",
      "innkeeper",
      "merchant",
      "scholar"
    )) {
      TOWNSFOLK.put(
        role,
        ENTITIES.register("npc_" + role, () ->
          EntityType.Builder.<Townsfolk>of(Townsfolk::new, MobCategory.MISC)
            .sized(0.6F, 1.95F)
            .eyeHeight(1.7F)
            .clientTrackingRange(10)
            .build("npc_" + role)
        )
      );
    }
  }

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<TownGuard>
  > GUARD = ENTITIES.register("npc_guard", () ->
    EntityType.Builder.<TownGuard>of(TownGuard::new, MobCategory.MISC)
      .sized(0.6F, 2)
      .eyeHeight(1.7F)
      .clientTrackingRange(10)
      .build("npc_guard")
  );

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<SpellEntity>
  > SPELL = ENTITIES.register("spell", () ->
    EntityType.Builder.<SpellEntity>of(SpellEntity::new, MobCategory.MISC)
      .sized(1, 1)
      .clientTrackingRange(8)
      .updateInterval(2)
      .fireImmune()
      .noSave()
      .noSummon()
      .build("spell")
  );

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<RealmArrow>
  > ARROW = ENTITIES.register("arrow", () ->
    EntityType.Builder.<RealmArrow>of(RealmArrow::new, MobCategory.MISC)
      .sized(0.5F, 0.5F)
      .eyeHeight(0.13F)
      .clientTrackingRange(4)
      .updateInterval(20)
      .build("arrow")
  );

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<FireBomb>
  > FIRE_BOMB = ENTITIES.register("fire_bomb", () ->
    EntityType.Builder.<FireBomb>of(FireBomb::new, MobCategory.MISC)
      .sized(0.3F, 0.3F)
      .clientTrackingRange(4)
      .updateInterval(10)
      .build("fire_bomb")
  );

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<SpiritWolf>
  > SPIRIT_WOLF = ENTITIES.register("spirit_wolf", () ->
    EntityType.Builder.<SpiritWolf>of(SpiritWolf::new, MobCategory.MISC)
      .sized(0.8F, 1.3F)
      .eyeHeight(1.1F)
      .clientTrackingRange(10)
      .noSave()
      .fireImmune()
      .build("spirit_wolf")
  );

  private static EntityType<RealmMob> build(MobKind kind) {
    EntityType.Builder<RealmMob> builder = EntityType.Builder.<RealmMob>of(
      kind.id.equals("first_king") ? FirstKing::new : RealmMob::new,
      MobCategory.MONSTER
    )
      .sized(kind.width, kind.height)
      .eyeHeight(kind.height * 0.85F)
      .clientTrackingRange(10);
    if (kind.realm == Realm.EMBER) builder.fireImmune();
    return builder.build(kind.id);
  }

  public static EntityType<RealmMob> mob(String id) {
    return MOBS.get(id).get();
  }

  public static void registerAttributes(EntityAttributeCreationEvent event) {
    for (MobKind kind : MobKinds.all()) {
      event.put(mob(kind.id), RealmMob.attributes(kind).build());
    }
    TOWNSFOLK.values().forEach(type ->
      event.put(type.get(), Townsfolk.attributes().build())
    );
    event.put(GUARD.get(), TownGuard.attributes().build());
    event.put(SPIRIT_WOLF.get(), Wolf.createAttributes().build());
  }

  // Castles refill themselves in the dark, like nether fortresses do.
  public static void registerSpawns(RegisterSpawnPlacementsEvent event) {
    for (MobKind kind : MobKinds.all()) {
      if (kind.rank != MobKind.Rank.MOB) continue;
      event.register(
        mob(kind.id),
        kind.movement == MobKind.Movement.SWIM
          ? SpawnPlacementTypes.IN_WATER
          : SpawnPlacementTypes.ON_GROUND,
        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
        ModEntities::canSpawn,
        RegisterSpawnPlacementsEvent.Operation.REPLACE
      );
    }
  }

  /**
   * By day creatures walk around in the eight lands only, and bandits
   * everywhere. There are never many of them.
   */
  private static boolean canSpawn(
    EntityType<RealmMob> type,
    ServerLevelAccessor level,
    MobSpawnType reason,
    BlockPos pos,
    RandomSource random
  ) {
    if (Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) {
      return true;
    }
    MobKind kind = MobKinds.get(EntityType.getKey(type).getPath());
    boolean bandit = kind.bandit;
    if (!bandit && isInItsCastle(level, pos, kind.realm)) {
      return (
        random.nextInt(4) == 0 &&
        Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)
      );
    }
    if (!bandit && Land.of(level.getBiome(pos)) == null) return false;
    return (
      random.nextInt(bandit ? 30 : 12) == 0 &&
      Monster.checkAnyLightMonsterSpawnRules(
        type,
        level,
        reason,
        pos,
        random
      ) &&
      level
        .getEntitiesOfClass(RealmMob.class, new AABB(pos).inflate(56, 24, 56))
        .size() < 3
    );
  }

  // Lamps don't keep them out of their own halls.
  private static boolean isInItsCastle(
    ServerLevelAccessor level,
    BlockPos pos,
    Realm realm
  ) {
    if (!(level instanceof ServerLevel world)) return false;
    Structure castle = world
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE)
      .get(FallenCrowns.id(realm.castle));
    return (
      castle != null &&
      world.structureManager().getStructureWithPieceAt(pos, castle).isValid()
    );
  }

  private ModEntities() {}
}
