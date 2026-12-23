package com.nexolith.fallencrowns.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** Random like villages, but it keeps its distance from several others. */
public class SpacedPlacement extends RandomSpreadStructurePlacement {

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

  public static final MapCodec<SpacedPlacement> CODEC =
    RecordCodecBuilder.mapCodec(placement ->
      placement
        .group(
          Codec.intRange(1, 4096)
            .fieldOf("spacing")
            .forGetter(SpacedPlacement::spacing),
          Codec.intRange(0, 4096)
            .fieldOf("separation")
            .forGetter(SpacedPlacement::separation),
          ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(spaced ->
            spaced.salt()
          ),
          Neighbor.CODEC.listOf()
            .fieldOf("away_from")
            .forGetter(spaced -> spaced.neighbors)
        )
        .apply(placement, SpacedPlacement::new)
    );

  private final List<Neighbor> neighbors;

  private SpacedPlacement(
    int spacing,
    int separation,
    int salt,
    List<Neighbor> neighbors
  ) {
    super(spacing, separation, RandomSpreadType.LINEAR, salt);
    this.neighbors = neighbors;
  }

  @Override
  public boolean applyInteractionsWithOtherStructures(
    ChunkGeneratorStructureState state,
    int x,
    int z
  ) {
    for (Neighbor neighbor : neighbors) {
      if (state.hasStructureChunkInRange(neighbor.set, x, z, neighbor.chunks)) {
        return false;
      }
    }
    return super.applyInteractionsWithOtherStructures(state, x, z);
  }

  @Override
  public StructurePlacementType<?> type() {
    return ModStructures.SPACED.get();
  }
}
