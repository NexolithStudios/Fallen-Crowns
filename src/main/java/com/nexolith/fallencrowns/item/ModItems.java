package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
  public static final DeferredRegister.Items ITEMS =
    DeferredRegister.createItems(FallenCrowns.MOD_ID);

  public static final DeferredItem<GreatswordItem> IRON_GREATSWORD =
    ITEMS.register("iron_greatsword", () -> new GreatswordItem(Tiers.IRON));

  private ModItems() {}
}
