package com.nexolith.fallencrowns.skill;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.net.PlacePayload;
import com.nexolith.fallencrowns.sound.Surroundings;
import com.nexolith.fallencrowns.story.Tales;
import com.nexolith.fallencrowns.world.land.Land;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Where experience comes from: fights, quests and new places. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class HeroXp {

  private static final double SHARE_RANGE = 48;
  private static final int LOOK_AROUND_TICKS = 40;

  /** Castles, towns and everything else worth finding. */
  public static final TagKey<Structure> PLACES = TagKey.create(
    Registries.STRUCTURE,
    FallenCrowns.id("places")
  );

  /** What a finished quest is worth. */
  public static int quest(Realm realm) {
    return 40 + realm.tier() * 20;
  }

  private static int kill(LivingEntity enemy) {
    if (enemy instanceof Dragon dragon) {
      return 200 + dragon.breed().realm.tier() * 50;
    }
    if (!(enemy instanceof RealmMob mob)) {
      float health = enemy.getMaxHealth();
      return health >= 150 ? 250 : Mth.clamp(Math.round(health / 6), 1, 40);
    }
    MobKind kind = mob.kind();
    int tier = kind.realm.tier();
    return switch (kind.rank) {
      case MOB -> 5 + tier * 3;
      case MINI_BOSS -> 50 + tier * 25;
      case BOSS -> 250 + tier * 100;
    };
  }

  private static int place(ResourceLocation id) {
    for (Realm realm : Realm.values()) {
      if (id.getPath().equals(realm.castle)) return 60 + realm.tier() * 20;
      if (id.getPath().startsWith(realm.id + "_")) {
        return 20 + realm.tier() * 10;
      }
    }
    return isGreat(id) ? 40 : 25;
  }

  /** Castles and towns have a name of their own. */
  public static boolean isGreat(ResourceLocation id) {
    if (id.getPath().equals("crownrest")) return true;
    for (Realm realm : Realm.values()) {
      if (id.getPath().equals(realm.castle)) return true;
    }
    return false;
  }

  // Everyone nearby gets all of it, so friends never steal each other's kills.
  @SubscribeEvent
  static void onDeath(LivingDeathEvent event) {
    LivingEntity enemy = event.getEntity();
    if (
      !(enemy instanceof Enemy || isWildDragon(enemy)) ||
      !(enemy.level() instanceof ServerLevel level) ||
      !(enemy.getKillCredit() instanceof ServerPlayer)
    ) return;
    for (ServerPlayer player : List.copyOf(level.players())) {
      if (!player.isSpectator() && player.distanceTo(enemy) <= SHARE_RANGE) {
        Heroes.addXp(player, kill(enemy));
      }
    }
  }

  private static boolean isWildDragon(LivingEntity enemy) {
    return enemy instanceof Dragon dragon && dragon.isWild();
  }

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (
      event.getEntity() instanceof ServerPlayer player &&
      (player.tickCount + player.getId()) % LOOK_AROUND_TICKS == 0 &&
      !player.isSpectator()
    ) lookAround(player);
  }

  private static void lookAround(ServerPlayer player) {
    ServerLevel level = player.serverLevel();
    Land land = Land.of(level.getBiome(player.blockPosition()));
    if (land != null) {
      ResourceLocation id = land.biome.location();
      int xp = 40 + land.realm.tier() * 15;
      String name = id.toLanguageKey("biome");
      discover(player, id.hashCode(), name, xp, land.realm.level());
    }

    StructureStart start = level
      .structureManager()
      .getStructureWithPieceAt(player.blockPosition(), PLACES);
    if (!start.isValid()) {
      Surroundings.tell(player, null);
      return;
    }

    long place =
      start.getChunkPos().toLong() * 31 +
      level.dimension().location().hashCode();
    ResourceLocation id = level
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE)
      .getKey(start.getStructure());
    Surroundings.tell(player, id);
    discover(player, place, id.toLanguageKey("structure"), place(id), 0);
    Tales.visit(player, id);
  }

  private static void discover(
    ServerPlayer player,
    long place,
    String name,
    int xp,
    int level
  ) {
    Hero hero = Heroes.of(player);
    if (hero.places().contains(place)) return;
    List<Long> places = new ArrayList<>(hero.places());
    places.add(place);
    Heroes.set(player, new Hero(hero.level(), hero.xp(), hero.ranks(), places));
    PacketDistributor.sendToPlayer(player, new PlacePayload(name, xp, level));
    Heroes.addXp(player, xp);
  }

  private HeroXp() {}
}
