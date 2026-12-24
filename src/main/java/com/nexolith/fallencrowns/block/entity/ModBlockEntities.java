package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

  public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
    DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FallenCrowns.MOD_ID);

  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<StationBlockEntity>
  > STATION = BLOCK_ENTITIES.register("station", () ->
    BlockEntityType.Builder.of(
      StationBlockEntity::new,
      ModBlocks.ROYAL_FORGE.get(),
      ModBlocks.EXPEDITION_CAMPFIRE.get()
    ).build(null)
  );
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<AltarBlockEntity>
  > ALTAR = register(
    "awakening_altar",
    AltarBlockEntity::new,
    ModBlocks.AWAKENING_ALTAR
  );
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<RealmChestBlockEntity>
  > CHEST = BLOCK_ENTITIES.register("realm_chest", () ->
    BlockEntityType.Builder.of(
      RealmChestBlockEntity::new,
      ModBlocks.CHESTS.values()
        .stream()
        .map(DeferredBlock::get)
        .toArray(Block[]::new)
    ).build(null)
  );
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<BossGateBlockEntity>
  > GATE = register("boss_gate", BossGateBlockEntity::new, ModBlocks.BOSS_GATE);
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<CrownGateBlockEntity>
  > CROWN_GATE = register(
    "crown_gate",
    CrownGateBlockEntity::new,
    ModBlocks.CROWN_GATE
  );
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<SpikeTrapBlockEntity>
  > SPIKES = register(
    "spike_trap",
    SpikeTrapBlockEntity::new,
    ModBlocks.SPIKE_TRAP
  );
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<GraveBlockEntity>
  > GRAVE = register("soul_grave", GraveBlockEntity::new, ModBlocks.SOUL_GRAVE);
  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<PedestalBlockEntity>
  > PEDESTAL = register(
    "crown_pedestal",
    PedestalBlockEntity::new,
    ModBlocks.CROWN_PEDESTAL
  );

  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<DragonEggBlockEntity>
  > DRAGON_EGG = BLOCK_ENTITIES.register("dragon_egg", () ->
    BlockEntityType.Builder.of(
      DragonEggBlockEntity::new,
      ModBlocks.DRAGON_EGGS.values()
        .stream()
        .map(DeferredBlock::get)
        .toArray(Block[]::new)
    ).build(null)
  );

  private static <T extends BlockEntity> DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<T>
  > register(
    String name,
    BlockEntityType.BlockEntitySupplier<T> factory,
    DeferredBlock<? extends Block> block
  ) {
    return BLOCK_ENTITIES.register(name, () ->
      BlockEntityType.Builder.of(factory, block.get()).build(null)
    );
  }

  private ModBlockEntities() {}
}
