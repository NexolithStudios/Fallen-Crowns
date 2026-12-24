package com.nexolith.fallencrowns.item;

import com.mojang.serialization.Codec;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.loot.Find;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {

  public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
    DeferredRegister.create(
      Registries.DATA_COMPONENT_TYPE,
      FallenCrowns.MOD_ID
    );

  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Boolean>
  > AWAKENED = COMPONENTS.register("awakened", () ->
    DataComponentType.<Boolean>builder()
      .persistent(Codec.BOOL)
      .networkSynchronized(ByteBufCodecs.BOOL)
      .build()
  );

  /** Hits left on a sharpened weapon. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Integer>
  > SHARPENED = number("sharpened");

  /** How much damage the sharpening adds. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Integer>
  > EDGE = number("edge");

  /** Which of its spells a tome casts. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Integer>
  > PAGE = number("page");

  /** How much water is left in a waterskin. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Integer>
  > SIPS = number("sips");

  /** Water that nobody boiled. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Boolean>
  > RAW = COMPONENTS.register("raw", () ->
    DataComponentType.<Boolean>builder()
      .persistent(Codec.BOOL)
      .networkSynchronized(ByteBufCodecs.BOOL)
      .build()
  );

  /** The quality and bonuses of a find. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Find>
  > FIND = COMPONENTS.register("find", () ->
    DataComponentType.<Find>builder()
      .persistent(Find.CODEC)
      .networkSynchronized(Find.STREAM_CODEC)
      .build()
  );

  /** Whose lost page this is. */
  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Realm>
  > REALM = COMPONENTS.register("realm", () ->
    DataComponentType.<Realm>builder()
      .persistent(Realm.CODEC)
      .networkSynchronized(
        ByteBufCodecs.VAR_INT.map(Realm::byIndex, Realm::ordinal)
      )
      .build()
  );

  private static DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Integer>
  > number(String name) {
    return COMPONENTS.register(name, () ->
      DataComponentType.<Integer>builder()
        .persistent(Codec.INT)
        .networkSynchronized(ByteBufCodecs.VAR_INT)
        .build()
    );
  }

  private ModComponents() {}
}
