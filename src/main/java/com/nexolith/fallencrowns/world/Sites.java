package com.nexolith.fallencrowns.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;

/** Which castle stands on a site, asked before it is built. */
final class Sites {

  private static final int REMEMBERED = 2048;

  private record Site(RandomState world, ChunkPos chunk) {}

  // Worlds are built by many threads at once.
  private static final Map<Site, String> KNOWN = new ConcurrentHashMap<>();

  /** Whether this chunk is the spot next to that castle. */
  static boolean isBeside(GenerationContext context, ResourceLocation castle) {
    return context
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE_SET)
      .stream()
      .map(StructureSet::placement)
      .filter(BesidePlacement.class::isInstance)
      .map(BesidePlacement.class::cast)
      .anyMatch(placement -> {
        ChunkPos site = placement.siteOf(context.seed(), context.chunkPos());
        return (
          site != null &&
          castle.toString().equals(castleAt(context, placement.sites(), site))
        );
      });
  }

  private static String castleAt(
    GenerationContext context,
    StructureSet set,
    ChunkPos chunk
  ) {
    if (KNOWN.size() > REMEMBERED) KNOWN.clear();
    Site site = new Site(context.randomState(), chunk);
    String known = KNOWN.get(site);
    if (known == null) {
      known = pick(context, set, chunk);
      KNOWN.put(site, known);
    }
    return known;
  }

  /** Rolls the same dice as the game: by weight, until one of them fits. */
  private static String pick(
    GenerationContext context,
    StructureSet set,
    ChunkPos chunk
  ) {
    WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
    random.setLargeFeatureSeed(context.seed(), chunk.x, chunk.z);
    List<StructureSelectionEntry> left = new ArrayList<>(set.structures());
    int total = left.stream().mapToInt(StructureSelectionEntry::weight).sum();
    while (!left.isEmpty()) {
      int roll = random.nextInt(total);
      int i = 0;
      while ((roll -= left.get(i).weight()) >= 0) i++;
      StructureSelectionEntry entry = left.remove(i);
      total -= entry.weight();
      if (fits(context, entry.structure().value(), chunk)) {
        return entry.structure().getRegisteredName();
      }
    }
    return "";
  }

  private static boolean fits(
    GenerationContext context,
    Structure structure,
    ChunkPos chunk
  ) {
    return structure
      .findValidGenerationPoint(
        new GenerationContext(
          context.registryAccess(),
          context.chunkGenerator(),
          context.biomeSource(),
          context.randomState(),
          context.structureTemplateManager(),
          context.seed(),
          chunk,
          context.heightAccessor(),
          structure.biomes()::contains
        )
      )
      .isPresent();
  }

  private Sites() {}
}
