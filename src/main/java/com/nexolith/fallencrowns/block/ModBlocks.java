package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.mount.DragonBreed;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every block. Each one gets an item too, except the gate filler. */
public final class ModBlocks {

  public static final DeferredRegister.Blocks BLOCKS =
    DeferredRegister.createBlocks(FallenCrowns.MOD_ID);

  private static final ToIntFunction<BlockState> WHEN_LIT = state ->
    state.getValue(BlockStateProperties.LIT) ? 15 : 0;

  // ---- stations ----

  public static final DeferredBlock<ForgeBlock> ROYAL_FORGE = add(
    "royal_forge",
    () ->
      new ForgeBlock(
        stone()
          .lightLevel(state -> 7)
          .noOcclusion()
      )
  );
  public static final DeferredBlock<AltarBlock> AWAKENING_ALTAR = add(
    "awakening_altar",
    () ->
      new AltarBlock(
        stone()
          .lightLevel(state -> 9)
          .noOcclusion()
      )
  );
  public static final DeferredBlock<CampfireBlock> EXPEDITION_CAMPFIRE = add(
    "expedition_campfire",
    () -> new CampfireBlock(wood().lightLevel(WHEN_LIT).noOcclusion())
  );
  public static final DeferredBlock<PedestalBlock> CROWN_PEDESTAL = add(
    "crown_pedestal",
    () -> new PedestalBlock(stone().noOcclusion())
  );
  public static final DeferredBlock<QuestBoardBlock> QUEST_BOARD = add(
    "quest_board",
    () -> new QuestBoardBlock(wood().noOcclusion())
  );
  public static final DeferredBlock<WaystoneBlock> WAYSTONE = add(
    "waystone",
    () ->
      new WaystoneBlock(
        stone()
          .strength(3.5F, 1200)
          .requiresCorrectToolForDrops()
          .lightLevel(state ->
            state.getValue(BlockStateProperties.LIT) ? 12 : 0
          )
          .noOcclusion()
      )
  );
  public static final DeferredBlock<CrownGateBlock> CROWN_GATE = add(
    "crown_gate",
    () ->
      new CrownGateBlock(
        stone()
          .strength(6, 1200)
          .lightLevel(state -> state.getValue(CrownGateBlock.OPEN) ? 15 : 6)
          .noOcclusion()
      )
  );
  public static final DeferredBlock<CrownGatePartBlock> CROWN_GATE_PART =
    BLOCKS.register("crown_gate_part", () ->
      new CrownGatePartBlock(
        stone().strength(6, 1200).noOcclusion().noLootTable()
      )
    );
  public static final DeferredBlock<DecorBlock> ARCANE_LECTERN = decor(
    "arcane_lectern",
    wood().lightLevel(state -> 6),
    14,
    16,
    14
  );

  // ---- castle parts ----

  public static final DeferredBlock<BossGateBlock> BOSS_GATE = add(
    "boss_gate",
    () ->
      new BossGateBlock(
        stone().strength(-1, 3600000).noOcclusion().noLootTable()
      )
  );
  public static final DeferredBlock<GatePartBlock> GATE_PART = BLOCKS.register(
    "boss_gate_part",
    () ->
      new GatePartBlock(
        stone().strength(-1, 3600000).noOcclusion().noLootTable()
      )
  );
  public static final DeferredBlock<SpikeTrapBlock> SPIKE_TRAP = add(
    "spike_trap",
    () -> new SpikeTrapBlock(stone().noOcclusion())
  );
  public static final DeferredBlock<GraveBlock> SOUL_GRAVE = add(
    "soul_grave",
    () ->
      new GraveBlock(
        stone()
          .strength(-1, 3600000)
          .lightLevel(state -> 8)
          .noOcclusion()
          .noLootTable()
      )
  );

  public static final Map<Realm, DeferredBlock<RealmChestBlock>> CHESTS =
    new EnumMap<>(Realm.class);

  public static final Map<
    DragonBreed,
    DeferredBlock<DragonEggBlock>
  > DRAGON_EGGS = new EnumMap<>(DragonBreed.class);

  static {
    for (DragonBreed breed : DragonBreed.values()) {
      DRAGON_EGGS.put(
        breed,
        add(breed.id + "_dragon_egg", () ->
          new DragonEggBlock(
            breed,
            stone()
              .strength(0.8F, 1200)
              .sound(SoundType.BONE_BLOCK)
              .lightLevel(state -> DragonEggBlock.glow(breed, state))
              .noOcclusion()
          )
        )
      );
    }
    for (Realm realm : Realm.values()) {
      CHESTS.put(
        realm,
        add(realm.blocks + "_chest", () ->
          new RealmChestBlock(realm, wood().strength(2.5F, 12).noOcclusion())
        )
      );
    }

    for (Realm realm : Realm.values()) castle(realm);

    ores(Realm.HOLD, "stone:", "deepslate:deepslate_");
    ores(Realm.EMBER, "netherrack:", "basalt:basalt_", "deepslate:deepslate_");
    ores(
      Realm.TIDE,
      "stone:",
      "deepslate:deepslate_",
      "prismarine:prismarine_"
    );
    ores(Realm.FROST, "stone:", "deepslate:deepslate_", "packed_ice:ice_");
    ores(
      Realm.BRIAR,
      "stone:",
      "deepslate:deepslate_",
      "mossy_cobblestone:mossy_"
    );
    ores(
      Realm.SUN,
      "sandstone:",
      "red_sandstone:red_sandstone_",
      "stone:stone_"
    );
    ores(Realm.STORM, "stone:", "deepslate:deepslate_", "calcite:calcite_");
    ores(
      Realm.VOID,
      "end_stone:",
      "deepslate:deepslate_",
      "obsidian:obsidian_"
    );
    for (Realm realm : Realm.values()) {
      Supplier<Properties> metal = () ->
        Properties.of()
          .mapColor(MapColor.METAL)
          .strength(5, 8)
          .requiresCorrectToolForDrops()
          .sound(SoundType.METAL);
      add(realm.metal + "_block", () -> new Block(metal.get()));
      add("raw_" + realm.metal + "_block", () -> new Block(metal.get()));
    }

    decor("gravestone", stone(), 14, 15, 8);
    decor("heroes_grave", stone(), 16, 23, 10);
    add("beacon_brazier", () ->
      new BrazierBlock(stone().lightLevel(WHEN_LIT).noOcclusion())
    );
    decor("supply_crate", wood(), 15, 14, 15);
    decor("clay_pot", pottery(), 12, 14, 11);
    decor("royal_vase", pottery(), 10, 17, 9);
    decor("weapon_rack", wood(), 16, 19, 10);
    decor("knight_statue", stone(), 14, 30, 13);
    decor("candle_cluster", candle(), 12, 10, 12);
    wallDecor("wall_sconce", candle().lightLevel(state -> 14), 6, 14, 8, 2);
    decor("chandelier", candle().lightLevel(state -> 15), 16, 15, 16);
    decor("royal_throne", wood(), 16, 30, 16);
    decor("training_dummy", wood(), 14, 30, 12);
    for (Realm realm : Realm.values()) {
      wallDecor(realm.id + "_banner", wood().noCollission(), 16, 16, 3, 0);
    }
  }

  private static void castle(Realm realm) {
    String name = realm.blocks;
    Supplier<Properties> brick = () ->
      Properties.of()
        .mapColor(MapColor.STONE)
        .strength(2.2F, 9)
        .requiresCorrectToolForDrops()
        .sound(SoundType.DEEPSLATE_BRICKS);
    DeferredBlock<Block> bricks = add(name + "_bricks", () ->
      new Block(brick.get())
    );
    add("cracked_" + name + "_bricks", () -> new Block(brick.get()));
    DeferredBlock<Block> tiles = add(name + "_tiles", () ->
      new Block(brick.get())
    );
    add("chiseled_" + name + "_bricks", () -> new Block(brick.get()));
    add(name + "_lamp", () -> new Block(brick.get().lightLevel(state -> 15)));
    add(name + "_pillar", () -> new RotatedPillarBlock(brick.get()));
    add(name + "_brick_stairs", () ->
      new StairBlock(bricks.get().defaultBlockState(), brick.get())
    );
    add(name + "_brick_slab", () -> new SlabBlock(brick.get()));
    add(name + "_brick_wall", () -> new WallBlock(brick.get().forceSolidOn()));
    add(name + "_tile_stairs", () ->
      new StairBlock(tiles.get().defaultBlockState(), brick.get())
    );
    add(name + "_tile_slab", () -> new SlabBlock(brick.get()));
  }

  /** Each host is "the block it sits in:the start of the ore's name". */
  private static void ores(Realm realm, String... hosts) {
    for (String host : hosts) {
      String[] parts = host.split(":", 2);
      add(parts[1] + realm.metal + "_ore", () ->
        new DropExperienceBlock(
          UniformInt.of(1 + realm.tier() / 2, 3 + realm.tier()),
          Properties.ofFullCopy(vanilla(parts[0]))
            .strength(3.5F + realm.tier() * 0.4F, 6)
            .requiresCorrectToolForDrops()
        )
      );
    }
  }

  private static Block vanilla(String name) {
    return BuiltInRegistries.BLOCK.get(
      ResourceLocation.withDefaultNamespace(name)
    );
  }

  private static DeferredBlock<DecorBlock> decor(
    String name,
    Properties properties,
    int width,
    int height,
    int depth
  ) {
    return add(name, () ->
      new DecorBlock(properties.noOcclusion(), width, height, depth)
    );
  }

  private static void wallDecor(
    String name,
    Properties properties,
    int width,
    int height,
    int depth,
    int bottom
  ) {
    add(name, () ->
      new WallDecorBlock(properties.noOcclusion(), width, height, depth, bottom)
    );
  }

  static <B extends Block> DeferredBlock<B> add(
    String name,
    Supplier<B> block
  ) {
    DeferredBlock<B> result = BLOCKS.register(name, block);
    ModItems.ITEMS.register(name, () ->
      new BlockItem(result.get(), new Item.Properties())
    );
    return result;
  }

  private static Properties stone() {
    return Properties.of()
      .mapColor(MapColor.STONE)
      .strength(3, 9)
      .sound(SoundType.DEEPSLATE_BRICKS);
  }

  private static Properties wood() {
    return Properties.of()
      .mapColor(MapColor.WOOD)
      .strength(2, 4)
      .sound(SoundType.WOOD);
  }

  private static Properties pottery() {
    return Properties.of()
      .mapColor(MapColor.TERRACOTTA_ORANGE)
      .strength(0.3F)
      .sound(SoundType.DECORATED_POT);
  }

  private static Properties candle() {
    return Properties.of()
      .mapColor(MapColor.SAND)
      .strength(0.4F)
      .lightLevel(state -> 12)
      .sound(SoundType.CANDLE);
  }

  private ModBlocks() {}
}
