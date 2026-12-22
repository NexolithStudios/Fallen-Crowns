package com.nexolith.fallencrowns;

import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.item.ModCreativeTabs;
import com.nexolith.fallencrowns.item.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(FallenCrowns.MOD_ID)
public class FallenCrowns {
  public static final String MOD_ID = "fallencrowns";

  public FallenCrowns(IEventBus modBus) {
    ModItems.ITEMS.register(modBus);
    ModCreativeTabs.TABS.register(modBus);
    Stagger.EFFECTS.register(modBus);
    Stagger.ATTACHMENTS.register(modBus);
  }

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
  }
}
