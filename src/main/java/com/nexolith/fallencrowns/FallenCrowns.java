package com.nexolith.fallencrowns;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(FallenCrowns.MOD_ID)
public class FallenCrowns {
  public static final String MOD_ID = "fallencrowns";

  public FallenCrowns(IEventBus modBus) {
    // register
  }

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
  }
}
