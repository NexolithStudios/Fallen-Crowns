package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Woods, leaves, plants, crystals and soils of the eight lands. */
public final class LandBlocks {

  /** Every block of this class by name. */
  public static final Map<String, DeferredBlock<? extends Block>> ALL =
    new LinkedHashMap<>();

  private static final Map<String, DeferredBlock<FlowerPotBlock>> POTTED =
    new LinkedHashMap<>();

  static {
    wood("charred", MapColor.COLOR_BLACK, 4);
    wood("thornwood", MapColor.TERRACOTTA_RED, 0);
    wood("palm", MapColor.SAND, 0);
    wood("pale", MapColor.TERRACOTTA_WHITE, 0);

    leaves("golden_leaves", MapColor.GOLD, "golden_leaf", 60, 0);
    leaves("rime_leaves", MapColor.ICE, "snow_crystal", 90, 0);
    leaves("rose_leaves", MapColor.COLOR_PINK, "rose_petal", 14, 0);
    leaves("palm_leaves", MapColor.PLANT, "", 0, 0);
    leaves("gale_leaves", MapColor.COLOR_BLUE, "", 0, 0);
    leaves("pale_leaves", MapColor.COLOR_PURPLE, "void_mote", 70, 5);
    leaves("cinder_leaves", MapColor.COLOR_ORANGE, "ember_ash", 40, 9);

    for (String tree : List.of(
      "golden",
      "rime",
      "thornwood",
      "palm",
      "gale",
      "pale",
      "charred"
    )) {
      sapling(tree);
    }

    flower("kingsbloom", MobEffects.DAMAGE_BOOST, 6, 0);
    flower("fireblossom", MobEffects.FIRE_RESISTANCE, 8, 9);
    flower("frostbell", MobEffects.SLOW_FALLING, 8, 3);
    flower("briar_rose", MobEffects.REGENERATION, 6, 0);
    flower("sunlily", MobEffects.SATURATION, 0.4F, 0);
    flower("voidbloom", MobEffects.NIGHT_VISION, 10, 7);
    add("glowcoral", () ->
      new LandPlant.Coral(
        plant(MapColor.COLOR_CYAN)
          .sound(SoundType.CORAL_BLOCK)
          .lightLevel(state -> 11)
      )
    );
    grass("windgrass", MapColor.COLOR_LIGHT_BLUE);
    grass("ashen_sprouts", MapColor.COLOR_GRAY);
    grass("pale_sprouts", MapColor.COLOR_PURPLE);

    crystal("ember_crystal", MapColor.COLOR_ORANGE, 12);
    crystal("frost_crystal", MapColor.ICE, 8);
    crystal("storm_crystal", MapColor.COLOR_YELLOW, 10);
    crystal("void_crystal", MapColor.COLOR_MAGENTA, 9);

    add("ash", () ->
      new Block(soil(MapColor.COLOR_GRAY).sound(SoundType.SOUL_SOIL))
    );
    add("pale_soil", () ->
      new Block(soil(MapColor.COLOR_GRAY).sound(SoundType.GRAVEL))
    );
    add("pale_turf", () ->
      new Block(soil(MapColor.COLOR_PURPLE).sound(SoundType.WET_GRASS))
    );
  }

  /** Loads this class, which is all it takes to register the blocks. */
  public static void init() {}

  public static Block get(String name) {
    return ALL.get(name).get();
  }

  public static void setup(FMLCommonSetupEvent event) {
    event.enqueueWork(() -> {
      FlowerPotBlock pot = (FlowerPotBlock) Blocks.FLOWER_POT;
      POTTED.forEach((name, potted) ->
        pot.addPlant(FallenCrowns.id(name), potted)
      );
      FireBlock fire = (FireBlock) Blocks.FIRE;
      ALL.forEach((name, block) -> {
        if (name.contains("charred") || name.startsWith("cinder")) return;
        if (name.endsWith("_leaves")) {
          fire.setFlammable(block.get(), 30, 60);
        } else if (name.contains("log") || name.endsWith("_wood")) {
          fire.setFlammable(block.get(), 5, 5);
        } else if (
          name.matches("(thornwood|palm|pale)_(planks|stairs|slab|fence.*)")
        ) {
          fire.setFlammable(block.get(), 5, 20);
        }
      });
    });
  }

  private static void wood(String name, MapColor color, int light) {
    BlockSetType set = BlockSetType.register(
      new BlockSetType(FallenCrowns.MOD_ID + ":" + name)
    );
    WoodType type = WoodType.register(
      new WoodType(FallenCrowns.MOD_ID + ":" + name, set)
    );
    Supplier<Properties> wood = () ->
      Properties.of()
        .mapColor(color)
        .strength(2, 3)
        .sound(SoundType.WOOD)
        .ignitedByLava();
    Supplier<Properties> bark = () ->
      wood
        .get()
        .strength(2)
        .lightLevel(state -> light);

    DeferredBlock<RotatedPillarBlock> strippedLog = add(
      "stripped_" + name + "_log",
      () -> new RotatedPillarBlock(wood.get())
    );
    DeferredBlock<RotatedPillarBlock> strippedWood = add(
      "stripped_" + name + "_wood",
      () -> new RotatedPillarBlock(wood.get())
    );
    add(name + "_log", () -> new LandLog(strippedLog, bark.get()));
    add(name + "_wood", () -> new LandLog(strippedWood, bark.get()));
    DeferredBlock<Block> planks = add(name + "_planks", () ->
      new Block(wood.get())
    );
    add(name + "_stairs", () ->
      new StairBlock(planks.get().defaultBlockState(), wood.get())
    );
    add(name + "_slab", () -> new SlabBlock(wood.get()));
    add(name + "_fence", () -> new FenceBlock(wood.get()));
    add(name + "_fence_gate", () -> new FenceGateBlock(type, wood.get()));
    add(name + "_door", () ->
      new DoorBlock(
        set,
        wood.get().strength(3).noOcclusion().pushReaction(PushReaction.DESTROY)
      )
    );
    add(name + "_trapdoor", () ->
      new TrapDoorBlock(
        set,
        wood.get().strength(3).noOcclusion().isValidSpawn(Blocks::never)
      )
    );
    add(name + "_pressure_plate", () ->
      new PressurePlateBlock(
        set,
        wood
          .get()
          .strength(0.5F)
          .noCollission()
          .pushReaction(PushReaction.DESTROY)
      )
    );
    add(name + "_button", () ->
      new ButtonBlock(
        set,
        30,
        wood
          .get()
          .strength(0.5F)
          .noCollission()
          .pushReaction(PushReaction.DESTROY)
      )
    );
  }

  private static void leaves(
    String name,
    MapColor color,
    String falling,
    int rarity,
    int light
  ) {
    Supplier<Properties> leaves = () ->
      Properties.ofFullCopy(Blocks.OAK_LEAVES)
        .mapColor(color)
        .sound(SoundType.CHERRY_LEAVES)
        .lightLevel(state -> light);
    add(name, () ->
      falling.isEmpty()
        ? new LeavesBlock(leaves.get())
        : new LandLeaves(falling, rarity, leaves.get())
    );
  }

  private static void sapling(String tree) {
    ResourceKey<ConfiguredFeature<?, ?>> grown = ResourceKey.create(
      Registries.CONFIGURED_FEATURE,
      FallenCrowns.id("tree/" + tree)
    );
    TreeGrower grower = new TreeGrower(
      FallenCrowns.MOD_ID + ":" + tree,
      Optional.empty(),
      Optional.of(grown),
      Optional.empty()
    );
    potted(
      tree + "_sapling",
      add(tree + "_sapling", () ->
        new LandPlant.Sapling(grower, plant(MapColor.PLANT).randomTicks())
      ),
      0
    );
  }

  private static void flower(
    String name,
    Holder<MobEffect> effect,
    float seconds,
    int light
  ) {
    potted(
      name,
      add(name, () ->
        new LandPlant.Flower(
          effect,
          seconds,
          plant(MapColor.PLANT)
            .offsetType(BlockBehaviour.OffsetType.XZ)
            .lightLevel(state -> light)
        )
      ),
      light
    );
  }

  private static void potted(
    String name,
    DeferredBlock<? extends Block> plant,
    int light
  ) {
    POTTED.put(
      name,
      ModBlocks.BLOCKS.register("potted_" + name, () ->
        new FlowerPotBlock(
          () -> (FlowerPotBlock) Blocks.FLOWER_POT,
          plant,
          Properties.of()
            .instabreak()
            .noOcclusion()
            .pushReaction(PushReaction.DESTROY)
            .lightLevel(state -> light)
        )
      )
    );
  }

  private static void grass(String name, MapColor color) {
    add(name, () ->
      new LandPlant(
        plant(color).replaceable().offsetType(BlockBehaviour.OffsetType.XZ)
      )
    );
  }

  private static void crystal(String name, MapColor color, int light) {
    add(name, () ->
      new AmethystClusterBlock(
        11,
        3,
        Properties.of()
          .mapColor(color)
          .forceSolidOn()
          .noOcclusion()
          .sound(SoundType.AMETHYST_CLUSTER)
          .strength(1.5F)
          .lightLevel(state -> light)
          .pushReaction(PushReaction.DESTROY)
      )
    );
  }

  private static Properties plant(MapColor color) {
    return Properties.of()
      .mapColor(color)
      .noCollission()
      .instabreak()
      .sound(SoundType.GRASS)
      .pushReaction(PushReaction.DESTROY);
  }

  private static Properties soil(MapColor color) {
    return Properties.of().mapColor(color).strength(0.5F);
  }

  private static <B extends Block> DeferredBlock<B> add(
    String name,
    Supplier<B> block
  ) {
    DeferredBlock<B> result = ModBlocks.add(name, block);
    ALL.put(name, result);
    return result;
  }

  private LandBlocks() {}
}
