package com.nexolith.fallencrowns.loot;

import com.mojang.serialization.Codec;
import com.nexolith.fallencrowns.item.RealmArmorItem;
import com.nexolith.fallencrowns.item.RealmBowItem;
import com.nexolith.fallencrowns.item.RealmShieldItem;
import com.nexolith.fallencrowns.item.StaffItem;
import com.nexolith.fallencrowns.item.TomeItem;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.trinket.TrinketItem;
import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/** What a find can give you on top, and what it can be found on. */
public enum Bonus implements StringRepresentable {
  MIGHT(3, Kind.WEAPON, Kind.BOW, Kind.MAGIC, Kind.RING, Kind.AMULET),
  PRECISION(2, Kind.WEAPON, Kind.BOW, Kind.MAGIC, Kind.RING, Kind.AMULET),
  CRUELTY(7, Kind.WEAPON, Kind.BOW, Kind.RING),
  LEECH(1.2F, Kind.WEAPON, Kind.RING, Kind.AMULET),
  SLAYING(4, Kind.WEAPON, Kind.BOW, Kind.MAGIC, Kind.AMULET),
  CRUSHING(7, Kind.WEAPON, Kind.SHIELD),
  MAGIC(4, Kind.MAGIC, Kind.HELMET, Kind.RING, Kind.AMULET),
  FOCUS(2.4F, Kind.MAGIC, Kind.HELMET, Kind.AMULET),
  HEALTH(
    1.5F,
    Kind.HELMET,
    Kind.CHEST,
    Kind.LEGS,
    Kind.BOOTS,
    Kind.SHIELD,
    Kind.CLOAK,
    Kind.RING
  ),
  WARD(1.3F, Kind.CHEST, Kind.LEGS, Kind.SHIELD, Kind.CLOAK),
  SPEED(2, Kind.BOOTS, Kind.CLOAK, Kind.RING),
  STAMINA(4, Kind.CHEST, Kind.LEGS, Kind.BOOTS, Kind.CLOAK, Kind.AMULET),
  HEALING(4, Kind.HELMET, Kind.CHEST, Kind.AMULET),
  THORNS(1, Kind.CHEST, Kind.LEGS, Kind.SHIELD),
  WISDOM(4, Kind.HELMET, Kind.RING, Kind.AMULET),
  FORTUNE(4, Kind.BOOTS, Kind.RING, Kind.AMULET);

  public enum Kind {
    WEAPON,
    BOW,
    MAGIC,
    SHIELD,
    HELMET,
    CHEST,
    LEGS,
    BOOTS,
    RING,
    AMULET,
    CLOAK;

    /** Null for everything that can't have bonuses. */
    @Nullable
    public static Kind of(Item item) {
      return switch (item) {
        case WeaponItem weapon -> WEAPON;
        case RealmBowItem bow -> BOW;
        case StaffItem staff -> MAGIC;
        case TomeItem tome -> MAGIC;
        case RealmShieldItem shield -> SHIELD;
        case RealmArmorItem armor -> of(armor.getType());
        case TrinketItem trinket -> trinket.trinket.slot.kind;
        default -> null;
      };
    }

    @Nullable
    private static Kind of(ArmorItem.Type type) {
      return switch (type) {
        case HELMET -> HELMET;
        case CHESTPLATE -> CHEST;
        case LEGGINGS -> LEGS;
        case BOOTS -> BOOTS;
        case BODY -> null;
      };
    }
  }

  public static final Codec<Bonus> CODEC = StringRepresentable.fromEnum(
    Bonus::values
  );
  public static final StreamCodec<ByteBuf, Bonus> STREAM_CODEC =
    ByteBufCodecs.VAR_INT.map(i -> values()[i], Bonus::ordinal);

  public final String id = name().toLowerCase(Locale.ROOT);

  /** For a weak find from the first realm. Later ones have about three times as much. */
  final float usual;

  private final Set<Kind> kinds;

  Bonus(float usual, Kind... kinds) {
    this.usual = usual;
    this.kinds = EnumSet.copyOf(Set.of(kinds));
  }

  boolean fits(Kind kind) {
    return kinds.contains(kind);
  }

  /** "+6% critical chance" */
  public MutableComponent line(int amount) {
    return Component.translatable("bonus.fallencrowns." + id, amount);
  }

  /** Goes in front of the name of the item. */
  Component adjective() {
    return Component.translatable("bonus.fallencrowns." + id + ".name");
  }

  @Override
  public String getSerializedName() {
    return id;
  }
}
