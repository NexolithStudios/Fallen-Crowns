package com.nexolith.fallencrowns.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * One big template. It only stands where the ground is even enough, and it
 * gets a foundation wherever it would float.
 */
public class CastleStructure extends Structure {

  private static final int SPOTS = 9;
  private static final int SKY = 256;
  private static final int STEP_ASIDE = 24;
  private static final int STEPS_ASIDE = 16;

  public static final MapCodec<CastleStructure> CODEC =
    RecordCodecBuilder.mapCodec(instance ->
      instance
        .group(
          settingsCodec(instance),
          StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(
            castle -> castle.pool
          ),
          Heightmap.Types.CODEC.optionalFieldOf("ground").forGetter(
            castle -> castle.ground
          ),
          Codec.INT.optionalFieldOf("height", 0).forGetter(
            castle -> castle.height
          ),
          Codec.INT.optionalFieldOf("max_slope", 16).forGetter(
            castle -> castle.maxSlope
          ),
          Codec.intRange(0, SPOTS - 1)
            .optionalFieldOf("level", SPOTS / 2)
            .forGetter(castle -> castle.level),
          Codec.intRange(0, 40)
            .optionalFieldOf("cellar", 0)
            .forGetter(castle -> castle.cellar),
          BlockState.CODEC.fieldOf("foundation").forGetter(
            castle -> castle.foundation
          ),
          Codec.INT.optionalFieldOf("foundation_depth", 64).forGetter(
            castle -> castle.foundationDepth
          ),
          Codec.BOOL.optionalFieldOf("turns", true).forGetter(
            castle -> castle.turns
          ),
          ResourceLocation.CODEC.optionalFieldOf("beside").forGetter(
            castle -> castle.beside
          )
        )
        .apply(instance, CastleStructure::new)
    );

  private final Holder<StructureTemplatePool> pool;
  private final Optional<Heightmap.Types> ground; // none in the nether
  private final int height; // above the ground, or from zero without it
  private final int maxSlope;
  private final int level; // 0 is the lowest spot, 8 the highest
  private final int cellar; // how many layers lie under the ground
  private final BlockState foundation;
  private final int foundationDepth;
  private final boolean turns; // or it always faces the same way
  private final Optional<ResourceLocation> beside; // only next to this one

  public CastleStructure(
    StructureSettings settings,
    Holder<StructureTemplatePool> pool,
    Optional<Heightmap.Types> ground,
    int height,
    int maxSlope,
    int level,
    int cellar,
    BlockState foundation,
    int foundationDepth,
    boolean turns,
    Optional<ResourceLocation> beside
  ) {
    super(settings);
    this.pool = pool;
    this.ground = ground;
    this.height = height;
    this.maxSlope = maxSlope;
    this.level = level;
    this.cellar = cellar;
    this.foundation = foundation;
    this.foundationDepth = foundationDepth;
    this.turns = turns;
    this.beside = beside;
  }

  @Override
  protected Optional<GenerationStub> findGenerationPoint(
    GenerationContext context
  ) {
    StructurePoolElement castle = pool
      .value()
      .getRandomTemplate(context.random());
    Rotation rotation = turns
      ? Rotation.getRandom(context.random())
      : Rotation.NONE;
    BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
    if (beside.isEmpty()) return build(context, castle, rotation, middle);

    // There is only one spot for it, so it is worth looking around a bit.
    if (!Sites.isBeside(context, beside.get())) return Optional.empty();
    for (int i = 0; i <= STEPS_ASIDE; i++) {
      // The middle first, then a circle around it, then a wider one.
      int far = STEP_ASIDE * ((i + 7) / 8);
      double turn = (i * Math.PI) / 4;
      BlockPos at = middle.offset(
        (int) (Math.cos(turn) * far),
        0,
        (int) (Math.sin(turn) * far)
      );
      Optional<GenerationStub> found = build(context, castle, rotation, at);
      if (found.isPresent()) return found;
    }
    return Optional.empty();
  }

  private Optional<GenerationStub> build(
    GenerationContext context,
    StructurePoolElement castle,
    Rotation rotation,
    BlockPos middle
  ) {
    if (!isRightBiome(context, middle)) return Optional.empty();

    StructureTemplateManager templates = context.structureTemplateManager();

    int y = height;
    if (ground.isPresent()) {
      Vec3i size = castle.getSize(templates, rotation);
      int[] heights = heights(context, ground.get(), middle, size);
      if (heights[SPOTS - 1] - heights[0] > maxSlope) return Optional.empty();
      // Between the islands of the end there is no ground at all.
      int bottom = context.heightAccessor().getMinBuildHeight();
      if (heights[0] <= bottom + 8) return Optional.empty();
      y += heights[level];
      // Anything lower would be flooded.
      if (ground.get() == Heightmap.Types.WORLD_SURFACE_WG) {
        y = Math.max(y, context.chunkGenerator().getSeaLevel() + 1);
      }
    }

    BlockPos center = castle
      .getBoundingBox(templates, BlockPos.ZERO, rotation)
      .getCenter();
    int floor = castle.getGroundLevelDelta() + cellar;
    BlockPos corner = new BlockPos(
      middle.getX() - center.getX(),
      y - floor,
      middle.getZ() - center.getZ()
    );
    return Optional.of(
      new GenerationStub(middle.atY(y), pieces ->
        pieces.addPiece(
          new PoolElementStructurePiece(
            templates,
            castle,
            corner,
            floor,
            rotation,
            castle.getBoundingBox(templates, corner, rotation),
            LiquidSettings.IGNORE_WATERLOGGING
          )
        )
      )
    );
  }

  // Asked first because it's a lot cheaper than measuring the ground. High up
  // there are no cave biomes in the way.
  private static boolean isRightBiome(GenerationContext context, BlockPos at) {
    return context
      .validBiome()
      .test(
        context
          .biomeSource()
          .getNoiseBiome(
            QuartPos.fromBlock(at.getX()),
            QuartPos.fromBlock(SKY),
            QuartPos.fromBlock(at.getZ()),
            context.randomState().sampler()
          )
      );
  }

  /** The ground at nine spots under the castle, from lowest to highest. */
  private static int[] heights(
    GenerationContext context,
    Heightmap.Types ground,
    BlockPos middle,
    Vec3i size
  ) {
    int[] heights = new int[SPOTS];
    for (int i = 0; i < SPOTS; i++) {
      heights[i] = context
        .chunkGenerator()
        .getFirstFreeHeight(
          middle.getX() + (((i % 3) - 1) * size.getX() * 2) / 5,
          middle.getZ() + ((i / 3 - 1) * size.getZ() * 2) / 5,
          ground,
          context.heightAccessor(),
          context.randomState()
        );
    }
    Arrays.sort(heights);
    return heights;
  }

  @Override
  public void afterPlace(
    WorldGenLevel world,
    StructureManager structures,
    ChunkGenerator generator,
    RandomSource random,
    BoundingBox chunk,
    ChunkPos chunkPos,
    PiecesContainer pieces
  ) {
    BoundingBox castle = pieces.calculateBoundingBox();
    int floor = castle.minY();
    int deepest = Math.max(
      world.getMinBuildHeight() + 1,
      floor - foundationDepth
    );
    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
    int endX = Math.min(chunk.maxX(), castle.maxX());
    int endZ = Math.min(chunk.maxZ(), castle.maxZ());
    for (int x = Math.max(chunk.minX(), castle.minX()); x <= endX; x++) {
      for (int z = Math.max(chunk.minZ(), castle.minZ()); z <= endZ; z++) {
        if (world.isEmptyBlock(at.set(x, floor, z))) continue;
        for (int y = floor - 1; y >= deepest; y--) {
          BlockState there = world.getBlockState(at.set(x, y, z));
          if (!there.isAir() && there.getFluidState().isEmpty()) break;
          world.setBlock(at, foundation, 2);
        }
      }
    }
  }

  @Override
  public StructureType<?> type() {
    return ModStructures.CASTLE.get();
  }
}
