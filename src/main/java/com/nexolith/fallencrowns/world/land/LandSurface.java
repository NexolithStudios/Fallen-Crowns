package com.nexolith.fallencrowns.world.land;

import static net.minecraft.world.level.levelgen.SurfaceRules.ifTrue;
import static net.minecraft.world.level.levelgen.SurfaceRules.isBiome;
import static net.minecraft.world.level.levelgen.SurfaceRules.noiseCondition;
import static net.minecraft.world.level.levelgen.SurfaceRules.sequence;
import static net.minecraft.world.level.levelgen.SurfaceRules.state;
import static net.minecraft.world.level.levelgen.SurfaceRules.steep;

import com.nexolith.fallencrowns.block.LandBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceRules.ConditionSource;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;

/** What the ground of each land is made of. */
public final class LandSurface {

  private static final ConditionSource TOP = SurfaceRules.ON_FLOOR;
  private static final ConditionSource UNDER = SurfaceRules.UNDER_FLOOR;
  private static final ConditionSource DEEP =
    SurfaceRules.VERY_DEEP_UNDER_FLOOR;
  private static final ConditionSource DRY = SurfaceRules.waterBlockCheck(
    -1,
    0
  );

  /** Ours come first and say nothing about any other biome. */
  public static RuleSource with(RuleSource others) {
    Block ash = LandBlocks.get("ash");
    Block turf = LandBlocks.get("pale_turf");
    Block soil = LandBlocks.get("pale_soil");
    RuleSource sand = sequence(
      ifTrue(
        TOP,
        sequence(
          ifTrue(SurfaceRules.ON_CEILING, of(Blocks.SANDSTONE)),
          of(Blocks.SAND)
        )
      ),
      ifTrue(DEEP, of(Blocks.SANDSTONE))
    );
    RuleSource lands = sequence(
      land(
        Land.ASHEN_WASTES,
        ifTrue(
          TOP,
          sequence(
            ifTrue(steep(), of(Blocks.BLACKSTONE)),
            spots(0.72, Blocks.MAGMA_BLOCK),
            spots(0.45, Blocks.BLACKSTONE),
            holes(-0.45, Blocks.SMOOTH_BASALT),
            of(ash)
          )
        ),
        ifTrue(UNDER, of(Blocks.SMOOTH_BASALT))
      ),
      land(Land.GOLDEN_DUNES, ifTrue(TOP, spots(0.62, Blocks.SANDSTONE)), sand),
      land(
        Land.HOLLOW_MARCHES,
        ifTrue(
          TOP,
          ifTrue(
            DRY,
            sequence(
              ifTrue(steep(), of(Blocks.TUFF)),
              spots(0.5, soil),
              holes(-0.55, Blocks.TUFF),
              of(turf)
            )
          )
        ),
        ifTrue(UNDER, of(soil))
      ),
      land(
        Land.STORMREACH,
        ifTrue(
          TOP,
          ifTrue(
            DRY,
            sequence(
              ifTrue(steep(), of(Blocks.ANDESITE)),
              spots(0.42, Blocks.STONE),
              holes(-0.5, Blocks.TUFF)
            )
          )
        )
      ),
      land(
        Land.ROSETHORN_WILDS,
        ifTrue(
          TOP,
          ifTrue(
            DRY,
            sequence(spots(0.28, Blocks.PODZOL), holes(-0.3, Blocks.MOSS_BLOCK))
          )
        )
      ),
      land(
        Land.RIMEWOOD,
        ifTrue(TOP, ifTrue(DRY, spots(0.35, Blocks.SNOW_BLOCK)))
      ),
      land(
        Land.KINGS_VALE,
        ifTrue(TOP, ifTrue(DRY, spots(0.7, Blocks.COARSE_DIRT)))
      ),
      land(Land.PEARL_REEF, ifTrue(TOP, spots(0.5, Blocks.CALCITE)), sand),
      land(Land.PALM_SHORE, sand)
    );
    return sequence(
      ifTrue(SurfaceRules.abovePreliminarySurface(), lands),
      others
    );
  }

  private static RuleSource land(Land land, RuleSource... rules) {
    return ifTrue(isBiome(land.biome), sequence(rules));
  }

  private static RuleSource spots(double from, Block block) {
    return ifTrue(noiseCondition(Noises.SURFACE, from), of(block));
  }

  private static RuleSource holes(double to, Block block) {
    return ifTrue(noiseCondition(Noises.SURFACE, -10, to), of(block));
  }

  private static RuleSource of(Block block) {
    return state(block.defaultBlockState());
  }

  private LandSurface() {}
}
