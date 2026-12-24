package com.nexolith.fallencrowns.quest;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModItems;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Six kinds of quest in each of the eight realms. */
public record Quest(Kind kind, Realm realm) {
  /** Champions and crowns belong to the story now, only old worlds ask. */
  public enum Kind {
    HUNT("captain", 10),
    CHAMPION("captain", 1),
    CROWN("captain", 1),
    METAL("blacksmith", 12),
    MEAL("innkeeper", 3),
    RELIC("scholar", 4);

    public final String giver;
    public final int goal;

    Kind(String giver, int goal) {
      this.giver = giver;
      this.goal = goal;
    }

    /** Bringing items instead of fighting. */
    boolean isDelivery() {
      return this == METAL || this == MEAL || this == RELIC;
    }
  }

  private static final List<String> MEALS = List.of(
    "hunters_stew",
    "ember_chili",
    "tide_chowder",
    "frostberry_pie",
    "forest_skewer",
    "honey_bread",
    "spiced_tea",
    "kings_roast"
  );
  private static final List<String> RELICS = List.of(
    "spectral_essence",
    "molten_core",
    "black_pearl",
    "wraith_silk",
    "heart_seed",
    "sun_gem",
    "charged_core",
    "void_eye"
  );

  public static Quest byIndex(int index) {
    Kind kind = Kind.values()[index / Realm.values().length];
    return new Quest(kind, Realm.byIndex(index % Realm.values().length));
  }

  public int index() {
    return kind.ordinal() * Realm.values().length + realm.ordinal();
  }

  public boolean isDelivery() {
    return kind.isDelivery();
  }

  /** What a delivery asks for. */
  public Item wanted() {
    return ModItems.get(
      switch (kind) {
        case MEAL -> MEALS.get(realm.ordinal());
        case RELIC -> RELICS.get(realm.ordinal());
        default -> realm.metal + "_ingot";
      }
    );
  }

  public List<ItemStack> rewards() {
    int tier = realm.tier();
    return switch (kind) {
      case HUNT -> List.of(coins(5 + tier), stack("awakening_dust", 1));
      case CHAMPION -> List.of(
        coins(10 + tier * 2),
        stack("crown_shard", 1),
        stack("awakening_dust", 2)
      );
      case CROWN -> List.of(
        coins(24 + tier * 4),
        stack("crown_shard", 2),
        stack("awakening_dust", 4)
      );
      case METAL -> List.of(
        coins(6 + tier),
        stack(
          tier < 3
            ? "fine_whetstone"
            : tier < 6
              ? "royal_whetstone"
              : "hollow_whetstone",
          2
        )
      );
      case MEAL -> List.of(coins(4 + tier), stack("healing_flask", 2));
      case RELIC -> List.of(
        coins(6 + tier),
        stack("realm_map", 1),
        stack("awakening_dust", 2)
      );
    };
  }

  private static ItemStack coins(int count) {
    return stack("crown_coin", count);
  }

  private static ItemStack stack(String item, int count) {
    return new ItemStack(ModItems.get(item), count);
  }

  private String key() {
    return "quest.fallencrowns." + kind.name().toLowerCase(Locale.ROOT);
  }

  public Component title() {
    return Component.translatable(
      key() + ".title",
      kind.isDelivery()
        ? wanted().getDescription()
        : Component.translatable("realm.fallencrowns." + realm.id)
    );
  }

  public Component description() {
    return Component.translatable(
      key() + ".desc",
      kind.goal,
      kind.isDelivery()
        ? wanted().getDescription()
        : Component.translatable("realm.fallencrowns." + realm.id)
    );
  }
}
