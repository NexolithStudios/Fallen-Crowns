package com.nexolith.fallencrowns.item;

import com.mojang.datafixers.util.Pair;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.MeleeWeapon;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.FireBomb;
import com.nexolith.fallencrowns.magic.Casting;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

/** What the usable items do. */
final class ItemUses {

  private static final TagKey<Structure> CASTLES = TagKey.create(
    Registries.STRUCTURE,
    FallenCrowns.id("castles")
  );
  private static final int SEARCH_RINGS = 40;

  static boolean blowHorn(ServerPlayer player, ItemStack stack) {
    if (
      !Casting.begin(player, "blow_horn", 48, 14, ItemUses::inspire)
    ) return false;
    return true;
  }

  private static void inspire(ServerPlayer player) {
    play(player, SoundEvents.RAID_HORN.value(), 4, 1);
    for (Player friend : player
      .level()
      .getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(24))) {
      friend.addEffect(new MobEffectInstance(ModEffects.KINGS_BLESSING, 600));
    }
  }

  static boolean throwBomb(ServerPlayer player, ItemStack stack) {
    FireBomb bomb = new FireBomb(player.level(), player);
    bomb.setItem(stack);
    bomb.shootFromRotation(
      player,
      player.getXRot(),
      player.getYRot(),
      -8,
      1,
      0.8F
    );
    player.level().addFreshEntity(bomb);
    play(player, SoundEvents.SPLASH_POTION_THROW, 0.7F, 0.7F);
    return true;
  }

  static boolean recall(ServerPlayer player, ItemStack stack) {
    DimensionTransition home = player.findRespawnPositionAndUseSpawnBlock(
      true,
      DimensionTransition.DO_NOTHING
    );
    play(player, SoundEvents.ENDERMAN_TELEPORT, 1, 0.8F);
    player.changeDimension(home);
    play(player, SoundEvents.ENDERMAN_TELEPORT, 1, 1.2F);
    return true;
  }

  static boolean readQuest(ServerPlayer player, ItemStack stack) {
    return Quests.offerHunt(player);
  }

  /** Says which castle is next, how far away it is and in which direction. */
  static boolean findCastle(ServerPlayer player, ItemStack stack) {
    Pair<BlockPos, Holder<Structure>> found = nextCastle(player);
    if (found == null) return nothingHere(player);

    BlockPos at = found.getFirst();
    double dx = at.getX() - player.getX();
    double dz = at.getZ() - player.getZ();
    int way = Mth.floor(
      Mth.positiveModulo(Math.toDegrees(Math.atan2(dx, -dz)) + 22.5, 360) / 45
    );
    player.displayClientMessage(
      Component.translatable(
        "message.fallencrowns.compass",
        name(found.getSecond()),
        (int) Math.sqrt(dx * dx + dz * dz),
        Component.translatable("message.fallencrowns.way." + way)
      ),
      false
    );
    play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1);
    return true;
  }

  /** Turns into a real map with the next castle on it. */
  static boolean drawMap(ServerPlayer player, ItemStack stack) {
    Pair<BlockPos, Holder<Structure>> found = nextCastle(player);
    if (found == null) return nothingHere(player);

    ServerLevel level = player.serverLevel();
    BlockPos at = found.getFirst();
    ItemStack map = MapItem.create(
      level,
      at.getX(),
      at.getZ(),
      (byte) 2,
      true,
      true
    );
    MapItem.renderBiomePreviewMap(level, map);
    MapItemSavedData.addTargetDecoration(
      map,
      at,
      "castle",
      MapDecorationTypes.RED_X
    );
    map.set(DataComponents.ITEM_NAME, name(found.getSecond()));
    if (!player.getInventory().add(map)) player.drop(map, false);
    play(player, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1, 1);
    return true;
  }

  /** Sharpens the weapon in the other hand. */
  static UsableItem.Use sharpen(int damage, int hits) {
    return (player, stone) -> {
      ItemStack weapon =
        player.getMainHandItem() == stone
          ? player.getOffhandItem()
          : player.getMainHandItem();
      if (!(weapon.getItem() instanceof MeleeWeapon)) {
        player.displayClientMessage(
          Component.translatable("message.fallencrowns.whetstone"),
          true
        );
        return false;
      }
      weapon.set(ModComponents.EDGE.get(), damage);
      weapon.set(ModComponents.SHARPENED.get(), hits);
      play(player, SoundEvents.GRINDSTONE_USE, 1, 1.2F);
      return true;
    };
  }

  /**
   * The closest castle of the easiest realm this player hasn't beaten yet.
   * Once they are all beaten, or none of them is in this dimension, any castle.
   */
  @Nullable
  private static Pair<BlockPos, Holder<Structure>> nextCastle(
    ServerPlayer player
  ) {
    Registry<Structure> structures = player
      .serverLevel()
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE);
    for (Realm realm : Realm.values()) {
      if (Powers.of(player).has(Power.of(realm))) continue;
      Holder<Structure> castle = structures
        .getHolder(FallenCrowns.id(realm.castle))
        .orElse(null);
      if (castle == null) continue;
      Pair<BlockPos, Holder<Structure>> found = find(
        player,
        HolderSet.direct(castle)
      );
      if (found != null) return found;
    }
    return structures
      .getTag(CASTLES)
      .map(castles -> find(player, castles))
      .orElse(null);
  }

  @Nullable
  private static Pair<BlockPos, Holder<Structure>> find(
    ServerPlayer player,
    HolderSet<Structure> castles
  ) {
    ServerLevel level = player.serverLevel();
    return level
      .getChunkSource()
      .getGenerator()
      .findNearestMapStructure(
        level,
        castles,
        player.blockPosition(),
        SEARCH_RINGS,
        false
      );
  }

  private static boolean nothingHere(ServerPlayer player) {
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.no_castle"),
      true
    );
    return false;
  }

  private static Component name(Holder<Structure> castle) {
    ResourceLocation id = castle.unwrapKey().orElseThrow().location();
    return Component.translatable("structure.fallencrowns." + id.getPath());
  }

  private static void play(
    ServerPlayer player,
    SoundEvent sound,
    float volume,
    float pitch
  ) {
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        sound,
        SoundSource.PLAYERS,
        volume,
        pitch
      );
  }

  private ItemUses() {}
}
