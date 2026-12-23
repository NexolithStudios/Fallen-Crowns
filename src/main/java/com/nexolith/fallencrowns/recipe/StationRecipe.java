package com.nexolith.fallencrowns.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** A recipe for the Royal Forge or the campfire. The order doesn't matter. */
public record StationRecipe(
  Kind kind,
  List<SizedIngredient> ingredients,
  ItemStack result,
  int time
) implements Recipe<StationRecipe.Input> {
  public enum Kind {
    FORGING,
    CAMP_COOKING;

    public RecipeType<StationRecipe> type() {
      return this == FORGING
        ? ModRecipes.FORGING.get()
        : ModRecipes.CAMP_COOKING.get();
    }

    /** Always in the same order, so client and server can count them. */
    public List<StationRecipe> all(Level level) {
      return level
        .getRecipeManager()
        .getAllRecipesFor(type())
        .stream()
        .map(RecipeHolder::value)
        .sorted(
          Comparator.comparingInt(recipe ->
            Item.getId(recipe.result().getItem())
          )
        )
        .toList();
    }
  }

  public record Input(List<ItemStack> items) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
      return items.get(slot);
    }

    @Override
    public int size() {
      return items.size();
    }
  }

  @Override
  public boolean matches(Input input, Level level) {
    long filled = input
      .items()
      .stream()
      .filter(stack -> !stack.isEmpty())
      .count();
    return filled == ingredients.size() && slots(input.items()) != null;
  }

  /** Which slot each ingredient comes from, or null if it doesn't fit. */
  public int[] slots(List<ItemStack> stacks) {
    int[] slots = new int[ingredients.size()];
    return assign(stacks, 0, new boolean[stacks.size()], slots) ? slots : null;
  }

  private boolean assign(
    List<ItemStack> stacks,
    int index,
    boolean[] used,
    int[] slots
  ) {
    if (index == ingredients.size()) return true;
    for (int slot = 0; slot < stacks.size(); slot++) {
      if (
        used[slot] || !ingredients.get(index).test(stacks.get(slot))
      ) continue;
      used[slot] = true;
      slots[index] = slot;
      if (assign(stacks, index + 1, used, slots)) return true;
      used[slot] = false;
    }
    return false;
  }

  /** Enchantments and names of the old weapon or armor carry over. */
  @Override
  public ItemStack assemble(Input input, HolderLookup.Provider registries) {
    ItemStack made = result.copy();
    if (!made.isDamageableItem()) return made;
    for (ItemStack stack : input.items()) {
      if (!stack.isDamageableItem()) continue;
      made.set(
        DataComponents.ENCHANTMENTS,
        stack.get(DataComponents.ENCHANTMENTS)
      );
      made.set(
        DataComponents.CUSTOM_NAME,
        stack.get(DataComponents.CUSTOM_NAME)
      );
      break;
    }
    return made;
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {
    return true;
  }

  @Override
  public ItemStack getResultItem(HolderLookup.Provider registries) {
    return result;
  }

  @Override
  public NonNullList<Ingredient> getIngredients() {
    NonNullList<Ingredient> list = NonNullList.create();
    ingredients.forEach(sized -> list.add(sized.ingredient()));
    return list;
  }

  @Override
  public boolean isSpecial() {
    return true;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {
    return kind == Kind.FORGING
      ? ModRecipes.FORGING_SERIALIZER.get()
      : ModRecipes.CAMP_COOKING_SERIALIZER.get();
  }

  @Override
  public RecipeType<?> getType() {
    return kind.type();
  }

  public static final class Serializer
    implements RecipeSerializer<StationRecipe>
  {

    private final MapCodec<StationRecipe> codec;
    private final StreamCodec<
      RegistryFriendlyByteBuf,
      StationRecipe
    > streamCodec;

    public Serializer(Kind kind) {
      codec = RecordCodecBuilder.mapCodec(instance ->
        instance
          .group(
            SizedIngredient.FLAT_CODEC.listOf(1, 4)
              .fieldOf("ingredients")
              .forGetter(StationRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(
              StationRecipe::result
            ),
            Codec.INT.optionalFieldOf("time", 120).forGetter(
              StationRecipe::time
            )
          )
          .apply(instance, (ingredients, result, time) ->
            new StationRecipe(kind, ingredients, result, time)
          )
      );
      streamCodec = StreamCodec.composite(
        SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(4)),
        StationRecipe::ingredients,
        ItemStack.STREAM_CODEC,
        StationRecipe::result,
        ByteBufCodecs.VAR_INT,
        StationRecipe::time,
        (ingredients, result, time) ->
          new StationRecipe(kind, ingredients, result, time)
      );
    }

    @Override
    public MapCodec<StationRecipe> codec() {
      return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, StationRecipe> streamCodec() {
      return streamCodec;
    }
  }
}
