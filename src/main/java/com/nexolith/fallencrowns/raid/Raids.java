package com.nexolith.fallencrowns.raid;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.skill.Heroes;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Decides when a town gets attacked. There is at most one raid per town. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Raids {

  static final String RAIDER = "fallencrowns_raider";

  private static final int DAY = 24000;
  private static final int DUSK = 13000;
  private static final int LATE = 15000;
  private static final int LOOK_TICKS = 200;
  private static final int QUIET_DAYS = 4; // between two raids
  private static final int FIRST_LEVEL = 5; // nobody attacks a beginner
  private static final float CHANCE = 0.08F; // about every second evening

  private static final Map<BlockPos, TownRaid> RUNNING = new HashMap<>();

  /** Is there an attack on this town right now? */
  @Nullable
  public static TownRaid running(Town town) {
    return RUNNING.get(town.square());
  }

  /** Does this hero stand in the middle of an attack? */
  public static boolean isAround(ServerPlayer player) {
    return RUNNING.values()
      .stream()
      .anyMatch(raid -> raid.isNear(player));
  }

  /** After a raid the enemy needs a day before anyone can challenge it. */
  public static boolean canStart(ServerLevel level, Town town) {
    return (
      running(town) == null &&
      level.dimension() == Level.OVERWORLD &&
      Log.of(level).quietFor(level, town) >= DAY
    );
  }

  public static void start(ServerLevel level, Town town, ServerPlayer player) {
    if (running(town) != null) return;
    Log.of(level).raided(level, town);
    RUNNING.put(town.square(), new TownRaid(level, town, player));
  }

  @SubscribeEvent
  static void onTick(LevelTickEvent.Post event) {
    if (
      !(event.getLevel() instanceof ServerLevel level) ||
      level.dimension() != Level.OVERWORLD
    ) return;
    RUNNING.values().removeIf(raid -> !raid.tick());
    if (level.getGameTime() % LOOK_TICKS == 0) lookForPrey(level);
  }

  private static void lookForPrey(ServerLevel level) {
    long time = level.getDayTime() % DAY;
    if (time < DUSK || time > LATE) return;
    for (ServerPlayer player : level.players()) {
      if (
        player.isSpectator() || Heroes.of(player).level() < FIRST_LEVEL
      ) continue;
      Town town = Town.at(level, player.blockPosition());
      if (
        town != null &&
        running(town) == null &&
        Log.of(level).quietFor(level, town) >= QUIET_DAYS * DAY &&
        level.random.nextFloat() < CHANCE
      ) {
        start(level, town, player);
        return;
      }
    }
  }

  // Whoever was still fighting when the game got closed has gone home.
  @SubscribeEvent
  static void onJoin(EntityJoinLevelEvent event) {
    if (
      event.loadedFromDisk() &&
      event.getEntity().getTags().contains(RAIDER) &&
      RUNNING.values()
        .stream()
        .noneMatch(raid -> raid.owns(event.getEntity()))
    ) event.setCanceled(true);
  }

  @SubscribeEvent
  static void onStop(ServerStoppedEvent event) {
    RUNNING.clear();
  }

  /** Remembers when each town was attacked last. */
  private static final class Log extends SavedData {

    private static final SavedData.Factory<Log> FACTORY =
      new SavedData.Factory<>(Log::new, Log::load);

    private final Map<Long, Long> raids = new HashMap<>();

    static Log of(ServerLevel level) {
      return level
        .getDataStorage()
        .computeIfAbsent(FACTORY, "fallencrowns_raids");
    }

    long quietFor(ServerLevel level, Town town) {
      Long last = raids.get(town.square().asLong());
      return last == null ? Long.MAX_VALUE : level.getGameTime() - last;
    }

    void raided(ServerLevel level, Town town) {
      raids.put(town.square().asLong(), level.getGameTime());
      setDirty();
    }

    private static Log load(CompoundTag tag, HolderLookup.Provider lookup) {
      Log log = new Log();
      for (String town : tag.getAllKeys()) {
        log.raids.put(Long.parseLong(town), tag.getLong(town));
      }
      return log;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
      raids.forEach((town, time) -> tag.putLong(town.toString(), time));
      return tag;
    }
  }

  private Raids() {}
}
