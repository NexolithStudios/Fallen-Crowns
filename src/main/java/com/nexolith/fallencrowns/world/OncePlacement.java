package com.nexolith.fallencrowns.world;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** One single place in the whole world, right in its middle. */
public class OncePlacement extends StructurePlacement {

  public static final MapCodec<OncePlacement> CODEC = MapCodec.unit(
    OncePlacement::new
  );

  private OncePlacement() {
    super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, 0, Optional.empty());
  }

  @Override
  protected boolean isPlacementChunk(
    ChunkGeneratorStructureState state,
    int x,
    int z
  ) {
    return x == 0 && z == 0;
  }

  @Override
  public StructurePlacementType<?> type() {
    return ModStructures.ONCE.get();
  }
}
