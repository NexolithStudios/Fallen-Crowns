package com.nexolith.fallencrowns.recipe;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.recipe.StationRecipe.Kind;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {

  public static final DeferredRegister<RecipeType<?>> TYPES =
    DeferredRegister.create(Registries.RECIPE_TYPE, FallenCrowns.MOD_ID);
  public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
    DeferredRegister.create(Registries.RECIPE_SERIALIZER, FallenCrowns.MOD_ID);

  public static final DeferredHolder<
    RecipeType<?>,
    RecipeType<StationRecipe>
  > FORGING = TYPES.register("forging", () ->
    RecipeType.simple(FallenCrowns.id("forging"))
  );
  public static final DeferredHolder<
    RecipeType<?>,
    RecipeType<StationRecipe>
  > CAMP_COOKING = TYPES.register("camp_cooking", () ->
    RecipeType.simple(FallenCrowns.id("camp_cooking"))
  );

  public static final DeferredHolder<
    RecipeSerializer<?>,
    StationRecipe.Serializer
  > FORGING_SERIALIZER = SERIALIZERS.register("forging", () ->
    new StationRecipe.Serializer(Kind.FORGING)
  );
  public static final DeferredHolder<
    RecipeSerializer<?>,
    StationRecipe.Serializer
  > CAMP_COOKING_SERIALIZER = SERIALIZERS.register("camp_cooking", () ->
    new StationRecipe.Serializer(Kind.CAMP_COOKING)
  );

  private ModRecipes() {}
}
