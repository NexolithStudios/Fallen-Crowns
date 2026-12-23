package com.nexolith.fallencrowns.world.land;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;

/**
 * Decides where ordinary biomes give way to one of the eight lands. Terrain and
 * climate stay what they are: a desert can become the dunes, never the ice.
 */
public final class LandMap {

  /** The same noise that makes places wet or dry, read somewhere far away. */
  private static final int FAR = 1_200_000;

  /** Which land the wet and the dry places of a biome become, and how many. */
  private record Place(@Nullable Land wet, @Nullable Land dry, double edge) {}

  private static final Map<ResourceKey<Biome>, Place> PLACES = new HashMap<>();

  static {
    put(
      new Place(Land.KINGS_VALE, null, 0.09),
      Biomes.PLAINS,
      Biomes.SUNFLOWER_PLAINS,
      Biomes.CHERRY_GROVE
    );
    put(new Place(Land.KINGS_VALE, Land.STORMREACH, 0.14), Biomes.MEADOW);
    put(new Place(Land.KINGS_VALE, Land.HOLLOW_MARCHES, 0.16), Biomes.FOREST);
    put(
      new Place(Land.KINGS_VALE, Land.ROSETHORN_WILDS, 0.12),
      Biomes.FLOWER_FOREST,
      Biomes.BIRCH_FOREST,
      Biomes.OLD_GROWTH_BIRCH_FOREST
    );
    put(
      new Place(Land.ROSETHORN_WILDS, Land.HOLLOW_MARCHES, 0.1),
      Biomes.DARK_FOREST,
      Biomes.SWAMP,
      Biomes.MANGROVE_SWAMP,
      Biomes.JUNGLE,
      Biomes.SPARSE_JUNGLE,
      Biomes.BAMBOO_JUNGLE
    );
    put(
      new Place(Land.RIMEWOOD, Land.HOLLOW_MARCHES, 0.18),
      Biomes.TAIGA,
      Biomes.OLD_GROWTH_PINE_TAIGA,
      Biomes.OLD_GROWTH_SPRUCE_TAIGA
    );
    put(
      new Place(Land.RIMEWOOD, null, 0.09),
      Biomes.SNOWY_PLAINS,
      Biomes.SNOWY_TAIGA,
      Biomes.ICE_SPIKES,
      Biomes.GROVE
    );
    put(
      new Place(Land.GOLDEN_DUNES, Land.ASHEN_WASTES, 0.07),
      Biomes.DESERT,
      Biomes.SAVANNA,
      Biomes.SAVANNA_PLATEAU
    );
    put(
      new Place(null, Land.ASHEN_WASTES, 0),
      Biomes.BADLANDS,
      Biomes.ERODED_BADLANDS,
      Biomes.WOODED_BADLANDS
    );
    put(
      new Place(Land.STORMREACH, null, -0.1),
      Biomes.WINDSWEPT_HILLS,
      Biomes.WINDSWEPT_GRAVELLY_HILLS,
      Biomes.WINDSWEPT_FOREST,
      Biomes.WINDSWEPT_SAVANNA,
      Biomes.STONY_PEAKS,
      Biomes.STONY_SHORE
    );
    put(
      new Place(Land.PEARL_REEF, null, 0.09),
      Biomes.WARM_OCEAN,
      Biomes.LUKEWARM_OCEAN,
      Biomes.DEEP_LUKEWARM_OCEAN,
      Biomes.OCEAN,
      Biomes.DEEP_OCEAN
    );
    put(new Place(Land.PALM_SHORE, null, 0.09), Biomes.BEACH);
  }

  @SafeVarargs
  private static void put(Place place, ResourceKey<Biome>... biomes) {
    for (ResourceKey<Biome> biome : biomes) PLACES.put(biome, place);
  }

  private record Swap(
    @Nullable Holder<Biome> wet,
    @Nullable Holder<Biome> dry,
    double edge
  ) {}

  private final Map<Holder<Biome>, Swap> swaps = new IdentityHashMap<>();

  /** Knows only lands that this world really has. */
  public LandMap(Set<Holder<Biome>> possible) {
    Map<Land, Holder<Biome>> lands = new HashMap<>();
    for (Holder<Biome> biome : possible) {
      Land land = Land.of(biome);
      if (land != null) lands.put(land, biome);
    }
    for (Holder<Biome> biome : possible) {
      Place place = biome.unwrapKey().map(PLACES::get).orElse(null);
      if (place == null) continue;
      Holder<Biome> wet = lands.get(place.wet);
      Holder<Biome> dry = lands.get(place.dry);
      if (wet != null || dry != null) {
        swaps.put(biome, new Swap(wet, dry, place.edge));
      }
    }
  }

  public Holder<Biome> get(
    Holder<Biome> biome,
    int quartX,
    int quartZ,
    Climate.Sampler sampler
  ) {
    Swap swap = swaps.get(biome);
    if (swap == null) return biome;
    double noise = sampler
      .humidity()
      .compute(
        new SinglePointContext(
          QuartPos.toBlock(quartX) + FAR,
          0,
          QuartPos.toBlock(quartZ) - FAR
        )
      );
    if (swap.wet != null && noise > swap.edge) return swap.wet;
    if (swap.dry != null && noise < -swap.edge) return swap.dry;
    return biome;
  }
}
