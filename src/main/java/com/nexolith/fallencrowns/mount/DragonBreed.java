package com.nexolith.fallencrowns.mount;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** One kind of dragon for every realm. Each egg wants a different nest. */
public enum DragonBreed {
  ROYAL("royal", Realm.HOLD),
  EMBER("ember", Realm.EMBER),
  TIDE("tide", Realm.TIDE),
  FROST("frost", Realm.FROST),
  BRIAR("briar", Realm.BRIAR),
  SUN("sun", Realm.SUN),
  STORM("storm", Realm.STORM),
  VOID("void", Realm.VOID);

  private static final int HIGH_UP = 130;

  public final String id;
  public final Realm realm;
  private final TagKey<Biome> nests;

  DragonBreed(String id, Realm realm) {
    this.id = id;
    this.realm = realm;
    nests = TagKey.create(
      Registries.BIOME,
      FallenCrowns.id("has_structure/" + id + "_dragon_nest")
    );
  }

  public static DragonBreed byIndex(int index) {
    return values()[Math.floorMod(index, values().length)];
  }

  /** The kind that nests in this land. Elsewhere it could be any of them. */
  static DragonBreed at(ServerLevelAccessor level, BlockPos pos) {
    for (DragonBreed breed : values()) {
      if (level.getBiome(pos).is(breed.nests)) return breed;
    }
    return byIndex(level.getRandom().nextInt(values().length));
  }

  /** Is this the right place for one of its eggs? */
  public boolean likes(Level level, BlockPos pos) {
    return switch (this) {
      case ROYAL -> count(level, pos, 3, CampfireBlock::isLitCampfire) > 0;
      case EMBER -> count(level, pos, 2, DragonBreed::isHot) > 0;
      case TIDE -> count(level, pos, 1, state ->
        state.getFluidState().is(FluidTags.WATER)
      ) >= 2;
      case FROST -> count(
        level,
        pos,
        2,
        state -> state.is(BlockTags.ICE) || state.is(BlockTags.SNOW)
      ) >= 6;
      case BRIAR -> count(
        level,
        pos,
        3,
        state ->
          state.is(BlockTags.LEAVES) ||
          state.is(BlockTags.FLOWERS) ||
          state.is(Blocks.MOSS_BLOCK)
      ) >= 8;
      case SUN -> level.isDay() && !level.isRaining() && level.canSeeSky(pos);
      case STORM -> level.canSeeSky(pos) &&
        (pos.getY() >= HIGH_UP || level.isRaining());
      case VOID -> level.getBrightness(LightLayer.BLOCK, pos) <= 4 &&
        (level.dimension() == Level.END ||
          level.getBrightness(LightLayer.SKY, pos) <= 4);
    };
  }

  private static boolean isHot(BlockState state) {
    return (
      state.getFluidState().is(FluidTags.LAVA) ||
      state.is(BlockTags.FIRE) ||
      state.is(Blocks.MAGMA_BLOCK)
    );
  }

  private static int count(
    Level level,
    BlockPos pos,
    int range,
    Predicate<BlockState> wanted
  ) {
    int found = 0;
    for (BlockPos near : BlockPos.withinManhattan(pos, range, range, range)) {
      if (wanted.test(level.getBlockState(near))) found++;
    }
    return found;
  }
}
