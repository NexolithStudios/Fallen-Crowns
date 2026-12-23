package com.nexolith.fallencrowns.cutscene;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.nexolith.fallencrowns.FallenCrowns;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loads every film again with /reload, so you can edit them while playing. */
final class Films extends SimpleJsonResourceReloadListener {

  private static final Logger LOGGER = LoggerFactory.getLogger(Films.class);
  private static Map<ResourceLocation, Film> films = Map.of();

  Films() {
    super(new Gson(), "cutscene");
  }

  @Override
  protected void apply(
    Map<ResourceLocation, JsonElement> files,
    ResourceManager manager,
    ProfilerFiller profiler
  ) {
    Map<ResourceLocation, Film> loaded = new HashMap<>();
    files.forEach((id, json) ->
      Film.CODEC.parse(JsonOps.INSTANCE, json)
        .resultOrPartial(error ->
          LOGGER.error("Cutscene {} doesn't load: {}", id, error)
        )
        .ifPresent(film -> loaded.put(id, film))
    );
    films = loaded;
  }

  @Nullable
  static Film get(String boss, String scene) {
    return films.get(FallenCrowns.id(boss + "/" + scene));
  }
}
