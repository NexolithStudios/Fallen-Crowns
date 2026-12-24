package com.nexolith.fallencrowns.survival;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * config/fallencrowns-server.toml, also in the mod list's config screen. Every
 * part of surviving can be switched off here.
 */
public final class SurvivalSettings {

  private static final ModConfigSpec.Builder BUILDER =
    new ModConfigSpec.Builder();

  public static final ModConfigSpec.BooleanValue THIRST = BUILDER.comment(
    "Heroes have to drink."
  ).define("thirst", true);

  public static final ModConfigSpec.DoubleValue THIRST_SPEED = BUILDER.comment(
    "How fast heroes get thirsty. 2 is twice as fast."
  ).defineInRange("thirstSpeed", 1.0, 0.1, 5);

  public static final ModConfigSpec.BooleanValue RAW_WATER = BUILDER.comment(
    "Water from rivers and lakes can make you sick if nobody boiled it."
  ).define("rawWater", true);

  public static final ModConfigSpec.BooleanValue HEAT = BUILDER.comment(
    "Deserts, lava and the Nether are hot."
  ).define("heat", true);

  public static final ModConfigSpec.BooleanValue COLD = BUILDER.comment(
    "Snow, nights and wet clothes are cold."
  ).define("cold", true);

  public static final ModConfigSpec.DoubleValue BODY_SPEED = BUILDER.comment(
    "How fast heroes get warmer or colder. 2 is twice as fast."
  ).defineInRange("bodySpeed", 1.0, 0.1, 5);

  public static final ModConfigSpec.BooleanValue HARM = BUILDER.comment(
    "Thirst, heat and cold can cost hearts. Otherwise they only slow you down."
  ).define("harm", true);

  public static final ModConfigSpec SPEC = BUILDER.build();

  private SurvivalSettings() {}
}
