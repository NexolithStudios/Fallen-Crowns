package com.nexolith.fallencrowns.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/fallencrowns-client.toml, also in the mod list's config screen. */
public final class ClientSettings {

  private static final ModConfigSpec.Builder BUILDER =
    new ModConfigSpec.Builder();

  public static final ModConfigSpec.BooleanValue CUTSCENES = BUILDER.comment(
    "Show the films when a boss appears and when it falls."
  ).define("cutscenes", true);

  public static final ModConfigSpec.DoubleValue CAMERA_SHAKE = BUILDER.comment(
    "How much the camera shakes in films. 0 turns it off."
  ).defineInRange("cameraShake", 1.0, 0, 1);

  public static final ModConfigSpec SPEC = BUILDER.build();

  private ClientSettings() {}
}
