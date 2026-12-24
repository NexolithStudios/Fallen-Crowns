package com.nexolith.fallencrowns.mount;

import com.nexolith.fallencrowns.entity.ModEntities;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The entity types of everything you can ride. */
public final class ModMounts {

  /** The four beasts that live in the wild. */
  public static final Map<
    String,
    DeferredHolder<EntityType<?>, EntityType<Mount>>
  > BEASTS = new LinkedHashMap<>();

  public static final DeferredHolder<EntityType<?>, EntityType<Dragon>> DRAGON =
    ModEntities.ENTITIES.register("dragon", () ->
      build(MountKind.DRAGON, Dragon::new)
    );

  static {
    for (MountKind kind : MountKind.all()) {
      if (kind == MountKind.DRAGON) continue;
      BEASTS.put(
        kind.id,
        ModEntities.ENTITIES.register(kind.id, () -> build(kind, Mount::new))
      );
    }
  }

  private static <T extends Mount> EntityType<T> build(
    MountKind kind,
    EntityType.EntityFactory<T> factory
  ) {
    return EntityType.Builder.of(
      factory,
      kind.swims() ? MobCategory.WATER_CREATURE : MobCategory.CREATURE
    )
      .sized(kind.width, kind.height)
      .eyeHeight(kind.height * 0.95F)
      .clientTrackingRange(kind.flies() ? 14 : 10)
      .updateInterval(2)
      .build(kind.id);
  }

  /** Loads this class, so that its types get registered in time. */
  public static void init() {}

  public static void registerAttributes(EntityAttributeCreationEvent event) {
    event.put(DRAGON.get(), Dragon.attributes().build());
    for (MountKind kind : MountKind.all()) {
      if (kind != MountKind.DRAGON) {
        event.put(BEASTS.get(kind.id).get(), Mount.attributes(kind).build());
      }
    }
  }

  public static void registerSpawns(RegisterSpawnPlacementsEvent event) {
    BEASTS.forEach((id, type) -> {
      boolean swims = id.equals(MountKind.HIPPOCAMP.id);
      event.register(
        type.get(),
        swims ? SpawnPlacementTypes.IN_WATER : SpawnPlacementTypes.ON_GROUND,
        swims
          ? Heightmap.Types.OCEAN_FLOOR
          : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
        swims ? ModMounts::canSwim : ModMounts::canStand,
        RegisterSpawnPlacementsEvent.Operation.REPLACE
      );
    });
  }

  // Their lands have ground of every kind, so grass is not a must.
  private static boolean canStand(
    EntityType<Mount> type,
    ServerLevelAccessor level,
    MobSpawnType reason,
    BlockPos pos,
    RandomSource random
  ) {
    return isBright(level, pos) && level.getFluidState(pos).isEmpty();
  }

  private static boolean canSwim(
    EntityType<Mount> type,
    ServerLevelAccessor level,
    MobSpawnType reason,
    BlockPos pos,
    RandomSource random
  ) {
    return (
      level.getFluidState(pos.below()).is(FluidTags.WATER) &&
      level.getFluidState(pos.above()).is(FluidTags.WATER)
    );
  }

  private static boolean isBright(LevelAccessor level, BlockPos pos) {
    return level.getRawBrightness(pos, 0) > 8;
  }

  private ModMounts() {}
}
