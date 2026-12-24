package com.nexolith.fallencrowns.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.loot.Quality.Source;
import com.nexolith.fallencrowns.world.age.WorldAge;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Goes over everything our chests and creatures drop and rolls its quality. */
public class LootQuality extends LootModifier {

  public static final DeferredRegister<
    MapCodec<? extends IGlobalLootModifier>
  > MODIFIERS = DeferredRegister.create(
    NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
    FallenCrowns.MOD_ID
  );

  private static final DeferredHolder<
    MapCodec<? extends IGlobalLootModifier>,
    MapCodec<LootQuality>
  > CODEC = MODIFIERS.register("quality", () ->
    RecordCodecBuilder.mapCodec(instance ->
      codecStart(instance).apply(instance, LootQuality::new)
    )
  );

  public LootQuality(LootItemCondition[] conditions) {
    super(conditions);
  }

  @Override
  protected ObjectArrayList<ItemStack> doApply(
    ObjectArrayList<ItemStack> loot,
    LootContext context
  ) {
    if (
      !context
        .getQueriedLootTableId()
        .getNamespace()
        .equals(FallenCrowns.MOD_ID)
    ) return loot;
    Source source = source(context);
    float fortune = fortune(context);
    int age = WorldAge.of(context.getLevel());
    for (ItemStack stack : loot) {
      improve(stack, source, fortune, age, context.getRandom());
    }
    // The old kings took some of his light with them into the new age.
    if (source == Source.BOSS && age > 0) {
      loot.add(new ItemStack(ModItems.get("crownlight"), 1 + age / 3));
    }
    return loot;
  }

  private static Source source(LootContext context) {
    if (
      context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof
        RealmMob mob
    ) {
      return switch (mob.kind().rank) {
        case MOB -> Source.MOB;
        case MINI_BOSS -> Source.TREASURE;
        case BOSS -> Source.BOSS;
      };
    }
    String table = context.getQueriedLootTableId().getPath();
    return table.endsWith("treasure") || table.endsWith("dungeon")
      ? Source.TREASURE
      : Source.CHEST;
  }

  private static float fortune(LootContext context) {
    Player player = context.getParamOrNull(
      LootContextParams.LAST_DAMAGE_PLAYER
    );
    if (
      player == null &&
      context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof
        Player opener
    ) player = opener;
    return player == null ? 0 : Gear.percent(player, Bonus.FORTUNE);
  }

  /** Rolls a quality for things that can have one. */
  public static void improve(
    ItemStack stack,
    Source source,
    float fortune,
    int age,
    RandomSource random
  ) {
    if (
      Bonus.Kind.of(stack.getItem()) == null || Find.of(stack) != null
    ) return;
    // The weapons of the bosses are always as good as it gets.
    Quality quality =
      stack.getRarity() == Rarity.EPIC
        ? random.nextFloat() < age * 0.15F
          ? Quality.MYTHIC
          : Quality.LEGENDARY
        : Quality.roll(random, source, fortune, age);
    if (quality != null) Find.roll(stack, quality, random);
  }

  @Override
  public MapCodec<? extends IGlobalLootModifier> codec() {
    return CODEC.get();
  }
}
