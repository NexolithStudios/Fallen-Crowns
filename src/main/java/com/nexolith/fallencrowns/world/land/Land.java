package com.nexolith.fallencrowns.world.land;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** What is left of the eight realms in the overworld. The sea realm has two. */
public enum Land {
  KINGS_VALE(Realm.HOLD),
  ASHEN_WASTES(Realm.EMBER),
  PEARL_REEF(Realm.TIDE),
  PALM_SHORE(Realm.TIDE),
  RIMEWOOD(Realm.FROST),
  ROSETHORN_WILDS(Realm.BRIAR),
  GOLDEN_DUNES(Realm.SUN),
  STORMREACH(Realm.STORM),
  HOLLOW_MARCHES(Realm.VOID);

  /** True while the game builds a list of biomes that must not have ours. */
  public static final ThreadLocal<Boolean> VANILLA_ONLY =
    ThreadLocal.withInitial(() -> false);

  public final Realm realm;
  public final ResourceKey<Biome> biome = ResourceKey.create(
    Registries.BIOME,
    FallenCrowns.id(name().toLowerCase(Locale.ROOT))
  );

  Land(Realm realm) {
    this.realm = realm;
  }

  @Nullable
  public static Land of(Holder<Biome> biome) {
    for (Land land : values()) if (biome.is(land.biome)) return land;
    return null;
  }
}
