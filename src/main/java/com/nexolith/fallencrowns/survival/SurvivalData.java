package com.nexolith.fallencrowns.survival;

import com.mojang.serialization.Codec;
import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Lists that every data pack can add to, like
 * data/fallencrowns/data_maps/item/drinks.json.
 */
public final class SurvivalData {

  private static final DataMapType<Item, Drink> DRINKS = DataMapType.builder(
    FallenCrowns.id("drinks"),
    Registries.ITEM,
    Drink.CODEC
  )
    .synced(Drink.CODEC, false)
    .build();

  private static final DataMapType<Item, Clothing> CLOTHING =
    DataMapType.builder(
      FallenCrowns.id("clothing"),
      Registries.ITEM,
      Clothing.CODEC
    )
      .synced(Clothing.CODEC, false)
      .build();

  /** What warms or cools everybody who stands close to it. */
  private static final DataMapType<Block, Float> WARMTH = DataMapType.builder(
    FallenCrowns.id("warmth"),
    Registries.BLOCK,
    Codec.FLOAT
  ).build();

  public static void register(RegisterDataMapTypesEvent event) {
    event.register(DRINKS);
    event.register(CLOTHING);
    event.register(WARMTH);
  }

  @Nullable
  public static Drink drink(ItemStack stack) {
    return stack.getItemHolder().getData(DRINKS);
  }

  @Nullable
  public static Clothing clothing(ItemStack stack) {
    return stack.getItemHolder().getData(CLOTHING);
  }

  static float warmth(Block block) {
    Float warmth = block.builtInRegistryHolder().getData(WARMTH);
    return warmth == null ? 0 : warmth;
  }

  private SurvivalData() {}
}
