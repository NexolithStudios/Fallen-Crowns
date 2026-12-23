package com.nexolith.fallencrowns.raid;

import com.nexolith.fallencrowns.FallenCrowns;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** A place where people live. The square is in the middle of it. */
public record Town(BlockPos square, int radius) {
  private static final TagKey<Structure> TOWNS = TagKey.create(
    Registries.STRUCTURE,
    FallenCrowns.id("towns")
  );

  /** The town around this spot, or null in the wilderness. */
  @Nullable
  public static Town at(ServerLevel level, BlockPos pos) {
    StructureStart start = level
      .structureManager()
      .getStructureWithPieceAt(pos, TOWNS);
    if (!start.isValid()) return null;
    StructurePiece piece = start.getPieces().getFirst();
    BoundingBox box = piece.getBoundingBox();
    int floor =
      piece instanceof PoolElementStructurePiece whole
        ? whole.getGroundLevelDelta()
        : 1;
    return new Town(
      new BlockPos(
        box.getCenter().getX(),
        box.minY() + floor,
        box.getCenter().getZ()
      ),
      Math.max(box.getXSpan(), box.getZSpan()) / 2
    );
  }
}
