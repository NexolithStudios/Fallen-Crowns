package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

  public static final DeferredRegister<CreativeModeTab> TABS =
    DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FallenCrowns.MOD_ID);

  public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
    TABS.register("main", () ->
      CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.fallencrowns"))
        .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
        .icon(ModItems.IRON_GREATSWORD::toStack)
        .displayItems((params, output) ->
          ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get()))
        )
        .build()
    );

  private ModCreativeTabs() {}
}
