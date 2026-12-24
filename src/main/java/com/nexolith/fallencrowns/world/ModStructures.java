package com.nexolith.fallencrowns.world;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Castles, the town and camps are all the same type. See data/worldgen. */
public final class ModStructures {

  public static final DeferredRegister<StructureType<?>> TYPES =
    DeferredRegister.create(Registries.STRUCTURE_TYPE, FallenCrowns.MOD_ID);

  public static final DeferredHolder<
    StructureType<?>,
    StructureType<CastleStructure>
  > CASTLE = TYPES.register("castle", () -> () -> CastleStructure.CODEC);

  public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
    DeferredRegister.create(
      Registries.STRUCTURE_PLACEMENT,
      FallenCrowns.MOD_ID
    );

  public static final DeferredHolder<
    StructurePlacementType<?>,
    StructurePlacementType<SpacedPlacement>
  > SPACED = PLACEMENTS.register("spaced", () -> () -> SpacedPlacement.CODEC);

  public static final DeferredHolder<
    StructurePlacementType<?>,
    StructurePlacementType<OncePlacement>
  > ONCE = PLACEMENTS.register("once", () -> () -> OncePlacement.CODEC);

  public static final DeferredHolder<
    StructurePlacementType<?>,
    StructurePlacementType<BesidePlacement>
  > BESIDE = PLACEMENTS.register("beside", () -> () -> BesidePlacement.CODEC);

  private ModStructures() {}
}
