package com.nexolith.fallencrowns.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import org.jetbrains.annotations.Nullable;

/**
 * One spot next to every site of another structure set, like a barrow next to a
 * castle. It is the same grid, so /locate and the journal find it as well.
 */
public class BesidePlacement extends RandomSpreadStructurePlacement {

  private static final int TRIES = 48;
  private static final double GOLDEN_ANGLE = 2.4; // spreads the tries evenly

  /** Something to keep away from, in chunks. */
  private record Neighbor(Holder<StructureSet> set, int chunks) {
    private static final Codec<Neighbor> CODEC = RecordCodecBuilder.create(
      neighbor ->
        neighbor
          .group(
            StructureSet.CODEC.fieldOf("set").forGetter(Neighbor::set),
            Codec.intRange(1, 16).fieldOf("chunks").forGetter(Neighbor::chunks)
          )
          .apply(neighbor, Neighbor::new)
    );
  }

  public static final MapCodec<BesidePlacement> CODEC =
    RecordCodecBuilder.mapCodec(placement ->
      placement
        .group(
          StructureSet.CODEC.fieldOf("sites").forGetter(beside -> beside.sites),
          Codec.intRange(1, 16)
            .fieldOf("min")
            .forGetter(beside -> beside.min),
          Codec.intRange(1, 16)
            .fieldOf("max")
            .forGetter(beside -> beside.max),
          ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(beside ->
            beside.salt()
          ),
          Neighbor.CODEC.listOf()
            .fieldOf("away_from")
            .forGetter(beside -> beside.neighbors)
        )
        .apply(placement, BesidePlacement::new)
    );

  private final Holder<StructureSet> sites;
  private final int min;
  private final int max;
  private final List<Neighbor> neighbors;

  private BesidePlacement(
    Holder<StructureSet> sites,
    int min,
    int max,
    int salt,
    List<Neighbor> neighbors
  ) {
    super(2, 1, RandomSpreadType.LINEAR, salt);
    this.sites = sites;
    this.min = min;
    this.max = max;
    this.neighbors = neighbors;
  }

  StructureSet sites() {
    return sites.value();
  }

  private static RandomSpreadStructurePlacement grid(Holder<StructureSet> set) {
    return (RandomSpreadStructurePlacement) set.value().placement();
  }

  @Override
  public int spacing() {
    return grid(sites).spacing();
  }

  @Override
  public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
    ChunkPos site = grid(sites).getPotentialStructureChunk(seed, x, z);
    ChunkPos spot = spot(seed, site);
    return spot == null ? site : spot;
  }

  /** The closest free spot around a site, or null if it's too crowded. */
  @Nullable
  private ChunkPos spot(long seed, ChunkPos site) {
    WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
    random.setLargeFeatureWithSalt(seed, site.x, site.z, salt());
    double turn = random.nextDouble() * Math.PI * 2;
    for (int i = 0; i < TRIES; i++) {
      double far = min + ((max - min) * (double) i) / TRIES;
      ChunkPos spot = new ChunkPos(
        site.x + (int) Math.round(Math.cos(turn) * far),
        site.z + (int) Math.round(Math.sin(turn) * far)
      );
      if (isFree(seed, spot, site)) return spot;
      turn += GOLDEN_ANGLE;
    }
    return null;
  }

  private boolean isFree(long seed, ChunkPos spot, ChunkPos site) {
    for (Neighbor neighbor : neighbors) {
      RandomSpreadStructurePlacement grid = grid(neighbor.set);
      for (int cell = 0; cell < 9; cell++) {
        ChunkPos other = grid.getPotentialStructureChunk(
          seed,
          spot.x + ((cell % 3) - 1) * grid.spacing(),
          spot.z + (cell / 3 - 1) * grid.spacing()
        );
        if (
          !other.equals(site) &&
          other.getChessboardDistance(spot) < neighbor.chunks
        ) return false;
      }
    }
    return true;
  }

  /** The site that this chunk belongs to, or null if it's no spot at all. */
  @Nullable
  ChunkPos siteOf(long seed, ChunkPos chunk) {
    RandomSpreadStructurePlacement grid = grid(sites);
    for (int cell = 0; cell < 9; cell++) {
      ChunkPos site = grid.getPotentialStructureChunk(
        seed,
        chunk.x + ((cell % 3) - 1) * grid.spacing(),
        chunk.z + (cell / 3 - 1) * grid.spacing()
      );
      // Most chunks are too far away to be worth a closer look.
      int far = site.getChessboardDistance(chunk);
      if (far > max || far < min / 2) continue;
      if (chunk.equals(spot(seed, site))) return site;
    }
    return null;
  }

  @Override
  protected boolean isPlacementChunk(
    ChunkGeneratorStructureState state,
    int x,
    int z
  ) {
    return siteOf(state.getLevelSeed(), new ChunkPos(x, z)) != null;
  }

  @Override
  public StructurePlacementType<?> type() {
    return ModStructures.BESIDE.get();
  }
}
