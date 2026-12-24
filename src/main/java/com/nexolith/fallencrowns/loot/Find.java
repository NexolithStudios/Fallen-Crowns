package com.nexolith.fallencrowns.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.KingmakerItem;
import com.nexolith.fallencrowns.item.ModComponents;
import com.nexolith.fallencrowns.item.RealmArmorItem;
import com.nexolith.fallencrowns.item.RealmBowItem;
import com.nexolith.fallencrowns.item.RealmShieldItem;
import com.nexolith.fallencrowns.item.StaffItem;
import com.nexolith.fallencrowns.item.TomeItem;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.trinket.TrinketItem;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What makes one sword different from the next: its quality and its bonuses. */
public record Find(Quality quality, Map<Bonus, Integer> bonuses) {
  public static final Codec<Find> CODEC = RecordCodecBuilder.create(instance ->
    instance
      .group(
        Quality.CODEC.fieldOf("quality").forGetter(Find::quality),
        Codec.unboundedMap(Bonus.CODEC, Codec.INT)
          .fieldOf("bonuses")
          .forGetter(Find::bonuses)
      )
      .apply(instance, Find::new)
  );

  public static final StreamCodec<ByteBuf, Find> STREAM_CODEC =
    StreamCodec.composite(
      Quality.STREAM_CODEC,
      Find::quality,
      ByteBufCodecs.map(
        LinkedHashMap::new,
        Bonus.STREAM_CODEC,
        ByteBufCodecs.VAR_INT
      ),
      Find::bonuses,
      Find::new
    );

  @Nullable
  public static Find of(ItemStack stack) {
    return stack.get(ModComponents.FIND.get());
  }

  public static int bonus(ItemStack stack, Bonus bonus) {
    Find find = of(stack);
    return find == null ? 0 : find.bonuses().getOrDefault(bonus, 0);
  }

  /** Gives it new bonuses and a name to match. */
  public static void roll(
    ItemStack stack,
    Quality quality,
    RandomSource random
  ) {
    Bonus.Kind kind = Bonus.Kind.of(stack.getItem());
    if (kind == null) return;
    List<Bonus> possible = new ArrayList<>(
      Arrays.stream(Bonus.values())
        .filter(bonus -> bonus.fits(kind))
        .toList()
    );
    float strength = quality.strength * (0.9F + tier(stack.getItem()) * 0.1F);
    Map<Bonus, Integer> bonuses = new LinkedHashMap<>();
    Bonus best = null;
    float most = 0;
    while (bonuses.size() < quality.bonuses && !possible.isEmpty()) {
      Bonus bonus = possible.remove(random.nextInt(possible.size()));
      float luck = 0.75F + random.nextFloat() * 0.5F;
      bonuses.put(
        bonus,
        Math.max(1, Math.round(bonus.usual * strength * luck))
      );
      if (luck > most) {
        most = luck;
        best = bonus;
      }
    }
    stack.set(ModComponents.FIND.get(), new Find(quality, bonuses));
    stack.set(
      DataComponents.ITEM_NAME,
      Component.translatable(
        "bonus.fallencrowns.named",
        best.adjective(),
        stack.getItem().getName(stack)
      ).withColor(quality.color)
    );
  }

  /** From 1 to 8, or 0 for things without a realm. His own things are 9. */
  public static int tier(Item item) {
    if (
      item instanceof KingmakerItem ||
      (item instanceof RealmArmorItem armor && armor.isCrownforged())
    ) return 9;
    Realm realm = realm(item);
    return realm == null ? 0 : realm.tier();
  }

  @Nullable
  public static Realm realm(Item item) {
    return switch (item) {
      case WeaponItem weapon -> weapon.realm;
      case RealmBowItem bow -> bow.realm;
      case StaffItem staff -> staff.realm;
      case TomeItem tome -> tome.realm;
      case RealmShieldItem shield -> shield.realm;
      case RealmArmorItem armor -> armor.realm;
      case TrinketItem trinket -> trinket.trinket.realm;
      default -> null;
    };
  }
}
