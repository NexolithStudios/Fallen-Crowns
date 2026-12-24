package com.nexolith.fallencrowns.survival;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.item.ArmorSets;
import com.nexolith.fallencrowns.trinket.Trinket;
import com.nexolith.fallencrowns.trinket.Trinkets;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What the land, the weather and a fire do to a hero. All numbers are on the
 * same scale as {@link Body#warmth}: -10 is a blizzard, 0 a nice day in spring,
 * 10 the edge of a lava lake.
 */
public final class Climate {

  // Between these two temperatures of a biome nobody complains.
  private static final float CHILLY_LAND = 0.25F;
  private static final float WARM_LAND = 0.9F;
  private static final float DRY_LAND = 1.2F;

  private static final int TREE_LINE = 80; // it gets colder from here on up
  private static final float NIGHT = 3;
  private static final float DRY_NIGHT = 9; // nothing holds the heat
  private static final float RAIN = 3;
  private static final float SNOW = 2;
  private static final float SWIM = 3;
  private static final float ICE_BATH = 6;
  private static final float FLAMES = 4;

  private static final int REACH = 5; // of a campfire
  private static final float COZY = 1.5F;
  private static final float CHILLY = 3;
  private static final float MEAL = 5; // what a hot tea is worth
  private static final float FIRE_RESISTANCE = 0.3F;

  /** Where the warmth of this hero slowly goes to. */
  static float around(Player player) {
    Level level = player.level();
    BlockPos at = player.blockPosition();
    float air = air(level, at);
    Realm set = ArmorSets.fullSet(player);
    if (player.isInWater() && set != Realm.TIDE) {
      air -= temperature(level, at) < CHILLY_LAND ? ICE_BATH : SWIM;
    }
    air = besideFire(air, fire(level, player));
    if (player.isOnFire()) air += FLAMES;

    Clothing clothes = clothes(player);
    float cold = Math.max(0, -air) - clothes.warm();
    float heat = Math.max(0, air) - clothes.cool();
    if (player.hasEffect(ModEffects.WARMED)) cold -= MEAL;
    if (player.hasEffect(ModEffects.REFRESHED)) heat -= MEAL;
    if (player.hasEffect(MobEffects.FIRE_RESISTANCE)) heat *= FIRE_RESISTANCE;
    // Whoever wears these can't freeze. That's what they are for.
    if (
      set == Realm.FROST || Trinkets.wears(player, Trinket.FROST_CLOAK)
    ) cold = Math.min(cold, CHILLY);
    if (!SurvivalSettings.COLD.get()) cold = 0;
    if (!SurvivalSettings.HEAT.get()) heat = 0;
    return Mth.clamp(
      Math.max(0, heat) - Math.max(0, cold),
      -Body.LIMIT,
      Body.LIMIT
    );
  }

  /** The air at this spot, without fires. */
  static float air(Level level, BlockPos at) {
    float climate = temperature(level, at);
    float land =
      climate > WARM_LAND
        ? (climate - WARM_LAND) * 6
        : Math.min(0, (climate - CHILLY_LAND) * 10);
    // No sky, no weather: it's always the same.
    if (!level.dimensionType().hasSkyLight()) return land;

    land -= night(level) * (climate > DRY_LAND ? DRY_NIGHT : NIGHT);
    BlockPos head = at.above();
    if (level.canSeeSky(head)) return land - weather(level, head);
    float light = level.getBrightness(LightLayer.SKY, head) / 15F;
    return land * (0.2F + 0.4F * light);
  }

  /** 2 in a desert, 0.8 in the plains, 0 or less where it snows. */
  private static float temperature(Level level, BlockPos at) {
    float land = level
      .getBiome(at)
      .value()
      .getModifiedClimateSettings()
      .temperature();
    return land - Math.max(0, at.getY() - TREE_LINE) * 0.00125F;
  }

  /** 0 by day, 1 in the middle of the night. */
  private static float night(Level level) {
    float sun = Mth.cos(level.getTimeOfDay(1) * Mth.TWO_PI);
    return 1 - Mth.clamp(sun * 2 + 0.5F, 0, 1);
  }

  private static float weather(Level level, BlockPos at) {
    if (!level.isRaining()) return 0;
    return switch (level.getBiome(at).value().getPrecipitationAt(at)) {
      case Biome.Precipitation.RAIN -> RAIN;
      case Biome.Precipitation.SNOW -> SNOW;
      case Biome.Precipitation.NONE -> 0;
    };
  }

  // A fire makes a cold night cozy. To make a mild day hot takes more.
  private static float besideFire(float air, float fire) {
    if (fire <= 0) return air + fire;
    return air < COZY
      ? Math.min(Math.max(air, COZY), air + fire * 1.4F)
      : air + fire * 0.6F;
  }

  /** The strongest warm thing around, or else the coldest one. */
  private static float fire(Level level, Player player) {
    float warm = 0;
    float cold = 0;
    BlockPos feet = player.blockPosition();
    for (BlockPos at : BlockPos.betweenClosed(
      feet.offset(-REACH, -2, -REACH),
      feet.offset(REACH, 3, REACH)
    )) {
      BlockState state = level.getBlockState(at);
      if (state.isAir()) continue;
      float warmth = SurvivalData.warmth(state.getBlock());
      if (warmth == 0 || !isLit(state)) continue;
      double far = Math.sqrt(player.distanceToSqr(at.getCenter()));
      warmth *= (float) Math.max(0, 1 - far / (REACH + 1));
      warm = Math.max(warm, warmth);
      cold = Math.min(cold, warmth);
    }
    return warm > 0 ? warm : cold;
  }

  private static boolean isLit(BlockState state) {
    return (
      !state.hasProperty(BlockStateProperties.LIT) ||
      state.getValue(BlockStateProperties.LIT)
    );
  }

  private static Clothing clothes(Player player) {
    Clothing all = Clothing.NONE;
    for (ItemStack stack : player.getArmorSlots()) all = all.and(of(stack));
    for (ItemStack stack : Trinkets.of(player)) all = all.and(of(stack));
    return all;
  }

  private static Clothing of(ItemStack stack) {
    Clothing clothing = SurvivalData.clothing(stack);
    return clothing == null ? Clothing.NONE : clothing;
  }

  private Climate() {}
}
