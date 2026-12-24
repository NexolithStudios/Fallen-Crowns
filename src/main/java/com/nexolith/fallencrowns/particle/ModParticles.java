package com.nexolith.fallencrowns.particle;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Six particles for every realm, plus a few loose ones. */
public final class ModParticles {

  public static final DeferredRegister<ParticleType<?>> PARTICLES =
    DeferredRegister.create(Registries.PARTICLE_TYPE, FallenCrowns.MOD_ID);

  public static final Map<
    String,
    DeferredHolder<ParticleType<?>, SimpleParticleType>
  > ALL = new LinkedHashMap<>();

  static {
    for (Realm realm : Realm.values()) {
      for (String style : List.of(
        "spark",
        "wisp",
        "slash",
        "impact",
        "rune",
        "breath"
      )) {
        register(realm.id + "_" + style);
      }
    }
    for (String name : List.of(
      "blood_drop",
      "briar_leaf",
      "dodge_puff",
      "ember_ash",
      "golden_leaf",
      "healing_mote",
      "rose_petal",
      "sand_grain",
      "slam_dust",
      "snow_crystal",
      "stagger_star",
      "storm_feather",
      "tide_bubble",
      "void_mote"
    )) {
      register(name);
    }
  }

  private static void register(String name) {
    ALL.put(
      name,
      PARTICLES.register(name, () -> new SimpleParticleType(false))
    );
  }

  public static ParticleOptions of(Realm realm, String style) {
    return get(realm.id + "_" + style);
  }

  public static ParticleOptions get(String name) {
    DeferredHolder<ParticleType<?>, SimpleParticleType> particle = ALL.get(
      name
    );
    return particle == null ? ParticleTypes.POOF : particle.get();
  }

  private ModParticles() {}
}
