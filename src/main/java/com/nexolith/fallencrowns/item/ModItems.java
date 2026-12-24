package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.Stamina;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.MobKinds;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.mount.DragonBreed;
import com.nexolith.fallencrowns.mount.ModMounts;
import com.nexolith.fallencrowns.trinket.SealedRelicItem;
import com.nexolith.fallencrowns.trinket.Trinket;
import com.nexolith.fallencrowns.trinket.TrinketItem;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Every item. The order here is the order in the creative tab. */
public final class ModItems {

  public static final DeferredRegister.Items ITEMS =
    DeferredRegister.createItems(FallenCrowns.MOD_ID);

  static {
    for (Realm realm : Realm.values()) {
      ITEMS.register(realm.crown, () -> new CrownItem(realm, props()));
    }
    legendary("kingsfall", WeaponType.GREATSWORD, Realm.HOLD);
    legendary("dragonmaw", WeaponType.BATTLEAXE, Realm.EMBER);
    legendary("tidequeens_trident", WeaponType.SPEAR, Realm.TIDE);
    legendary("winterhorn_scythe", WeaponType.SCYTHE, Realm.FROST);
    legendary("rosethorn", WeaponType.SWORD, Realm.BRIAR);
    legendary("dawnsplitter", WeaponType.SWORD, Realm.SUN);
    legendary("thunderlance", WeaponType.SPEAR, Realm.STORM);
    legendary("crownsplitter", WeaponType.GREATSWORD, Realm.VOID);
    ITEMS.register("eightfold_crown", () -> new EightfoldCrownItem(props()));
    ITEMS.register("kingmaker", () ->
      new KingmakerItem(
        new SimpleTier(
          BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
          4000,
          10,
          12.5F,
          22,
          () -> Ingredient.of(get("crownlight"))
        ),
        props().rarity(Rarity.EPIC).fireResistant()
      )
    );
  }

  public static final DeferredItem<GreatswordItem> IRON_GREATSWORD =
    ITEMS.register("iron_greatsword", () ->
      new GreatswordItem(Tiers.IRON, null, props())
    );

  static {
    gear("iron", null, () -> Tiers.IRON);
    armor(ArmorSets.WAYFARER, null, 14);
    for (Realm realm : Realm.values()) {
      Tier tier = tier(realm);
      ITEMS.register(realm.metal + "_greatsword", () ->
        new GreatswordItem(tier, realm, props())
      );
      gear(realm.metal, realm, () -> tier);
      ITEMS.register(realm.metal + "_staff", () ->
        new StaffItem(realm, props())
      );
      ITEMS.register(realm.metal + "_tome", () -> new TomeItem(realm, props()));
      armor(realm.metal, realm, 26 + realm.tier() * 3);
    }
    armor(ArmorSets.CROWNFORGED, null, 56);

    for (Trinket trinket : Trinket.values()) {
      ITEMS.register(trinket.id, () -> new TrinketItem(trinket, props()));
    }
    ITEMS.register("riding_saddle", () -> new Item(props().stacksTo(1)));
    for (DragonBreed breed : DragonBreed.values()) {
      ITEMS.register(breed.id + "_dragon_scale", () ->
        new Item(props().rarity(Rarity.UNCOMMON))
      );
    }
    ITEMS.register("waterskin", () -> new WaterskinItem(props().stacksTo(1)));
    ITEMS.register("torn_page", () ->
      new TornPageItem(props().stacksTo(16).rarity(Rarity.UNCOMMON))
    );
    ITEMS.register("sealed_relic", () ->
      new SealedRelicItem(props().stacksTo(16).rarity(Rarity.RARE))
    );

    for (Realm realm : Realm.values()) {
      simple("raw_" + realm.metal);
      simple(realm.metal + "_ingot");
      simple(realm.metal + "_nugget");
      ITEMS.register(realm.id + "_key", () ->
        new Item(props().rarity(Rarity.UNCOMMON))
      );
    }
    for (String name : List.of(
      "tattered_crest",
      "spectral_essence",
      "imp_horn",
      "cinder_fang",
      "molten_core",
      "dragon_scale",
      "angler_lure",
      "reef_shell",
      "black_pearl",
      "frost_fur",
      "rime_shard",
      "wraith_silk",
      "thorn_quill",
      "spore_cap",
      "heart_seed",
      "scarab_shell",
      "sun_gem",
      "storm_feather",
      "gargoyle_stone",
      "charged_core",
      "void_eye",
      "rift_dust",
      "hollow_mask_shard",
      "crown_shard",
      "crownlight",
      "awakening_dust",
      "crown_coin",
      "silver_coin",
      "lockpick"
    ))
      simple(name);

    food("hunters_stew", 9, 0.9F, 6000, MobEffects.DAMAGE_BOOST, 60);
    food("kings_roast", 14, 1.0F, 12000, ModEffects.KINGS_BLESSING, 120);
    food("ember_chili", 8, 0.8F, 6000, MobEffects.FIRE_RESISTANCE, 180);
    food("tide_chowder", 9, 0.8F, 6000, MobEffects.WATER_BREATHING, 240);
    food("frostberry_pie", 7, 0.7F, 4800, MobEffects.REGENERATION, 10);
    food("honey_bread", 7, 0.7F, 0, MobEffects.REGENERATION, 5);
    food("travelers_rations", 6, 0.9F, 0, null, 0);
    food("forest_skewer", 8, 0.8F, 0, MobEffects.MOVEMENT_SPEED, 60);
    food("spiced_tea", 3, 0.6F, 3600, MobEffects.MOVEMENT_SPEED, 90);
    food("golden_tart", 6, 1.2F, 0, ModEffects.SUNBLESSED, 45);

    drink("healing_flask", UseAnim.DRINK, player -> player.heal(8));
    drink("stamina_tonic", UseAnim.DRINK, player -> {
      Stamina.refill(player);
      player.removeEffect(ModEffects.EXHAUSTED);
    });
    drink("warding_potion", UseAnim.DRINK, player ->
      player.addEffect(new MobEffectInstance(ModEffects.WARDED, 1800))
    );
    drink("purifying_draught", UseAnim.DRINK, player ->
      player
        .getActiveEffects()
        .stream()
        .map(MobEffectInstance::getEffect)
        .filter(
          effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL
        )
        .toList()
        .forEach(player::removeEffect)
    );
    drink("berserkers_brew", UseAnim.DRINK, player -> {
      player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
      player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600));
      player.addEffect(new MobEffectInstance(ModEffects.EXHAUSTED, 900));
    });
    drink("ancient_bandage", UseAnim.BOW, player -> {
      player.heal(4);
      player.removeEffect(ModEffects.BLEEDING);
    });

    usable("war_horn", ItemUses::blowHorn, 1800, false, 1);
    usable("fire_bomb", ItemUses::throwBomb, 20, true, 16);
    usable("recall_scroll", ItemUses::recall, 100, true, 16);
    usable("quest_scroll", ItemUses::readQuest, 20, true, 16);
    usable("realm_map", ItemUses::drawMap, 40, true, 16);
    usable("compass_of_crowns", ItemUses::findCastle, 200, false, 1);
    usable("common_whetstone", ItemUses.sharpen(1, 60), 10, true, 16);
    usable("fine_whetstone", ItemUses.sharpen(2, 80), 10, true, 16);
    usable("royal_whetstone", ItemUses.sharpen(3, 100), 10, true, 16);
    usable("hollow_whetstone", ItemUses.sharpen(5, 120), 10, true, 16);

    for (MobKind kind : MobKinds.all()) {
      ITEMS.register(kind.id + "_spawn_egg", () ->
        new DeferredSpawnEggItem(
          ModEntities.MOBS.get(kind.id),
          0x2A2A32,
          kind.color(),
          props()
        )
      );
    }
    for (String role : List.of(
      "captain",
      "blacksmith",
      "innkeeper",
      "merchant",
      "scholar"
    )) {
      ITEMS.register("npc_" + role + "_spawn_egg", () ->
        new DeferredSpawnEggItem(
          ModEntities.TOWNSFOLK.get(role),
          0x6B4A2F,
          0xE2C08D,
          props()
        )
      );
    }
    ITEMS.register("dragon_spawn_egg", () ->
      new DeferredSpawnEggItem(ModMounts.DRAGON, 0x5A1A1C, 0xFF7A18, props())
    );
    ModMounts.BEASTS.forEach((id, type) ->
      ITEMS.register(id + "_spawn_egg", () ->
        new DeferredSpawnEggItem(type, 0x6B4A2F, 0xE8D9B0, props())
      )
    );
    ITEMS.register("npc_guard_spawn_egg", () ->
      new DeferredSpawnEggItem(ModEntities.GUARD, 0x24407A, 0xD8B04A, props())
    );
  }

  /** Finds one of our items by name. Only works once the game has loaded. */
  public static Item get(String name) {
    return BuiltInRegistries.ITEM.get(FallenCrowns.id(name));
  }

  static Tier tier(Realm realm) {
    return new SimpleTier(
      BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
      500 + realm.tier() * 220,
      8,
      2.25F + realm.tier() * 0.75F,
      12 + realm.tier(),
      () -> Ingredient.of(get(realm.metal + "_ingot"))
    );
  }

  private static Item.Properties props() {
    return new Item.Properties();
  }

  private static void simple(String name) {
    ITEMS.registerSimpleItem(name);
  }

  private static void legendary(String name, WeaponType type, Realm realm) {
    Tier tier = new SimpleTier(
      BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
      1200 + realm.tier() * 300,
      9,
      4.5F + realm.tier() * 0.85F,
      18,
      () -> Ingredient.of(get(realm.metal + "_ingot"))
    );
    ITEMS.register(name, () ->
      new WeaponItem(
        type,
        tier,
        realm,
        props().rarity(Rarity.EPIC).fireResistant()
      )
    );
  }

  private static void gear(
    String metal,
    @Nullable Realm realm,
    Supplier<Tier> tier
  ) {
    for (WeaponType type : List.of(
      WeaponType.SWORD,
      WeaponType.DAGGER,
      WeaponType.SPEAR,
      WeaponType.BATTLEAXE,
      WeaponType.WARHAMMER
    )) {
      String name = metal + "_" + type.name().toLowerCase(Locale.ROOT);
      ITEMS.register(name, () ->
        new WeaponItem(type, tier.get(), realm, props())
      );
    }
    ITEMS.register(metal + "_bow", () -> new RealmBowItem(realm, props()));
    ITEMS.register(metal + "_arrow", () -> new RealmArrowItem(realm, props()));
    ITEMS.register(metal + "_shield", () ->
      new RealmShieldItem(realm, props())
    );
  }

  private static void armor(String set, @Nullable Realm realm, int durability) {
    for (ArmorItem.Type type : List.of(
      ArmorItem.Type.HELMET,
      ArmorItem.Type.CHESTPLATE,
      ArmorItem.Type.LEGGINGS,
      ArmorItem.Type.BOOTS
    )) {
      ITEMS.register(set + "_" + type.getName(), () ->
        new RealmArmorItem(
          set,
          realm,
          type,
          props().durability(type.getDurability(durability))
        )
      );
    }
  }

  // Warm meals also make you heartier for a while.
  private static void food(
    String name,
    int nutrition,
    float saturation,
    int heartyTicks,
    @Nullable Holder<MobEffect> effect,
    int seconds
  ) {
    FoodProperties.Builder food = new FoodProperties.Builder()
      .nutrition(nutrition)
      .saturationModifier(saturation)
      .alwaysEdible();
    if (heartyTicks > 0) {
      food.effect(
        () -> new MobEffectInstance(ModEffects.HEARTY_MEAL, heartyTicks),
        1
      );
    }
    if (effect != null) {
      food.effect(() -> new MobEffectInstance(effect, seconds * 20), 1);
    }
    ITEMS.registerSimpleItem(name, props().stacksTo(16).food(food.build()));
  }

  private static void drink(
    String name,
    UseAnim animation,
    Consumer<ServerPlayer> effect
  ) {
    ITEMS.register(name, () ->
      new DrinkItem(animation, effect, props().stacksTo(16))
    );
  }

  private static void usable(
    String name,
    UsableItem.Use use,
    int cooldown,
    boolean consumed,
    int stack
  ) {
    ITEMS.register(name, () ->
      new UsableItem(use, cooldown, consumed, props().stacksTo(stack))
    );
  }

  private ModItems() {}
}
