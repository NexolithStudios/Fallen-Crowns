package com.nexolith.fallencrowns.client.music;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.ClientSettings;
import com.nexolith.fallencrowns.client.screen.StorybookScreen;
import com.nexolith.fallencrowns.cutscene.Film.Cue;
import com.nexolith.fallencrowns.entity.FirstKing;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.net.CutscenePayload;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.sound.Surroundings;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import com.nexolith.fallencrowns.world.land.Land;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Picks the music. Fights come first, then towns, castles and the lands. Where
 * none of ours fits, Minecraft plays its own.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class MusicDirector {

  /** What should be heard. Without a sound it is silence. */
  private record Choice(@Nullable SoundEvent sound, boolean loops) {
    static final Choice SILENCE = new Choice(null, false);

    static Choice loop(SoundEvent sound) {
      return new Choice(sound, true);
    }

    static Choice once(SoundEvent sound) {
      return new Choice(sound, false);
    }
  }

  private static final Music TITLE = new Music(
    ModSounds.TITLE_MUSIC,
    20,
    100,
    true
  );

  // These two get louder and louder. The title of the film appears at the peak.
  private static final double DOOM_PEAK = 8.8;
  private static final double VICTORY_PEAK = 5;

  private static final int LOOK_EVERY = 10;
  private static final int BOSS_RANGE = 64;
  private static final int FOE_RANGE = 32;
  private static final int CALM_TICKS = 80;

  /** It is quiet for a minute or two between two songs. */
  private static final int SHORT_REST = 1200;
  private static final int LONG_REST = 3000;

  /** Towns and castles stop after four minutes, or they would go on forever. */
  private static final int LONG_SONG = 4800;

  /** Minecraft doesn't start its own song right after one of ours. */
  private static final int HUSH_TICKS = 600;

  private static final int SLOW = 60;
  private static final int FAST = 16;
  private static final int RETRY_TICKS = 20;

  private static final RandomSource RANDOM = RandomSource.create();

  @Nullable
  private static Track track;

  private static Surroundings surroundings = Surroundings.WILD;
  private static int age;
  private static int started;
  private static int rest;
  private static int hush;

  /** False while Minecraft may finish its own song. */
  private static boolean isStrict;

  /** Minecraft is playing one right now. */
  private static boolean isTaken;

  @Nullable
  private static SoundEvent foe;

  private static int foeLeft;

  @Nullable
  private static CutscenePayload film;

  private static double filmTime;
  private static boolean won;
  private static boolean mourned;

  /** A short melody is on, so everything else has to be quiet. */
  private static int jingleLeft;

  private static float underJingle;

  public static void enter(Surroundings place) {
    surroundings = place;
    rest = place == Surroundings.WILD ? SLOW * 2 : 0;
  }

  public static void startFilm(CutscenePayload payload) {
    film = payload;
    filmTime = 0;
    won = payload.victory();
    if (won) foeLeft = 0;
  }

  public static void endFilm() {
    film = null;
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null || mc.player == null) {
      forget();
      return;
    }
    // Picture books stop the world, but not the music.
    if (mc.isPaused() && !(mc.screen instanceof StorybookScreen)) return;
    age++;
    if (film != null) filmTime += 0.05;
    if (age % LOOK_EVERY == 0) lookForFoes(mc);
    if (foeLeft > 0) foeLeft--;
    if (jingleLeft > 0 && --jingleLeft == 0 && track != null) {
      track.fade(1, SLOW);
    }

    isStrict = false;
    Choice choice = ClientSettings.MUSIC.get() ? choose(mc) : null;
    if (choice != null) hush = HUSH_TICKS;
    else if (hush > 0) hush--;
    play(mc, choice);
  }

  private static void forget() {
    if (track != null) Minecraft.getInstance().getSoundManager().stop(track);
    track = null;
    surroundings = Surroundings.WILD;
    foeLeft = 0;
    film = null;
    won = false;
    rest = 100;
    hush = 0;
    isStrict = false;
  }

  /** Null if Minecraft should decide. */
  @Nullable
  private static Choice choose(Minecraft mc) {
    isStrict = true;
    if (film != null) return inFilm();
    if (won) return Choice.once(ModSounds.VICTORY.get());
    if (mc.screen instanceof DeathScreen) return afterDeath();
    mourned = false;
    if (mc.screen instanceof StorybookScreen) {
      return Choice.loop(ModSounds.STORY_MUSIC.get());
    }
    if (foeLeft > 0) return Choice.loop(foe);
    if (isPlaying(ModSounds.VICTORY)) return keep();
    if (mc.level.dimension() == Crownfall.LEVEL) {
      return Choice.loop(ModSounds.landMusic(Land.HOLLOW_MARCHES).get());
    }
    return switch (surroundings) {
      case TOWN -> inside(ModSounds.TOWN_MUSIC.get());
      case CASTLE -> inside(ModSounds.CASTLE_MUSIC.get());
      case RAID -> Choice.loop(ModSounds.BATTLE_MUSIC.get());
      case WILD -> inWild(mc);
    };
  }

  private static Choice inside(SoundEvent song) {
    if (isPlaying() && track.sound == song && age - started > LONG_SONG) {
      rest = Mth.nextInt(RANDOM, SHORT_REST, LONG_REST);
    }
    if (rest == 0) return Choice.loop(song);
    rest--;
    return Choice.SILENCE;
  }

  // A song always ends, even if the hero is in the next land by then.
  @Nullable
  private static Choice inWild(Minecraft mc) {
    if (isPlaying() && !track.isLoop()) return keep();
    isStrict = false;
    Land land = Land.of(mc.level.getBiome(mc.player.blockPosition()));
    if (land == null) return null;
    if (isTaken) rest = Math.max(rest, SHORT_REST);
    if (rest > 0) {
      rest--;
      return Choice.SILENCE;
    }
    return Choice.once(ModSounds.landMusic(land).get());
  }

  // Bosses get their song in the moment their name appears.
  private static Choice inFilm() {
    double title = 0;
    for (Cue cue : film.film().cues()) {
      if (cue.action().equals("title")) title = cue.at();
    }
    if (film.victory()) {
      return filmTime >= title - VICTORY_PEAK &&
        (won || isPlaying(ModSounds.VICTORY))
        ? Choice.once(ModSounds.VICTORY.get())
        : Choice.SILENCE;
    }
    if (filmTime < title - DOOM_PEAK) return Choice.SILENCE;
    if (filmTime < title) return Choice.once(ModSounds.DOOM.get());
    Entity boss = Minecraft.getInstance().level.getEntity(film.bossId());
    if (!(boss instanceof RealmMob mob)) return Choice.SILENCE;
    foe = song(mob);
    foeLeft = CALM_TICKS;
    return Choice.loop(foe);
  }

  private static Choice afterDeath() {
    return !mourned || isPlaying(ModSounds.FALLEN)
      ? Choice.once(ModSounds.FALLEN.get())
      : Choice.SILENCE;
  }

  private static Choice keep() {
    return new Choice(track.sound, track.isLoop());
  }

  private static boolean isPlaying() {
    return isActive(track);
  }

  private static boolean isPlaying(Supplier<SoundEvent> sound) {
    return isPlaying() && track.sound == sound.get();
  }

  private static boolean isActive(@Nullable SoundInstance song) {
    return (
      song != null && Minecraft.getInstance().getSoundManager().isActive(song)
    );
  }

  // ---- fights ----

  private static void lookForFoes(Minecraft mc) {
    SoundEvent found = null;
    for (Entity entity : mc.level.entitiesForRendering()) {
      double far = entity.distanceTo(mc.player);
      if (
        entity instanceof RealmMob mob &&
        mob.kind().rank != Rank.MOB &&
        mob.isAlive() &&
        mob.isAggressive()
      ) {
        if (mob.kind().isBoss() && far < BOSS_RANGE) {
          found = song(mob);
          break;
        }
        if (far < FOE_RANGE) found = ModSounds.BATTLE_MUSIC.get();
      } else if (
        entity instanceof Dragon dragon &&
        dragon.isWild() &&
        dragon.isAlive() &&
        dragon.isAggressive() &&
        far < BOSS_RANGE
      ) {
        found = ModSounds.BATTLE_MUSIC.get();
      }
    }
    if (found == null && surroundings == Surroundings.RAID) {
      found = ModSounds.BATTLE_MUSIC.get();
    }
    if (found == null) return;
    foe = found;
    foeLeft = CALM_TICKS;
  }

  private static SoundEvent song(RealmMob boss) {
    return boss instanceof FirstKing
      ? ModSounds.FIRST_KING_MUSIC.get()
      : ModSounds.bossMusic(boss.kind().realm).get();
  }

  // ---- playing ----

  private static void play(Minecraft mc, @Nullable Choice choice) {
    if (!isPlaying() && age - started > RETRY_TICKS) track = null;
    if (choice != null && track != null && track.sound == choice.sound) return;
    if (track != null) {
      boolean hurry = choice != null && (film != null || foeLeft > 0);
      // Nothing fades while the game is paused.
      if (mc.isPaused()) mc.getSoundManager().stop(track);
      else track.leave(hurry ? FAST : SLOW);
      track = null;
    }
    if (choice == null || choice.sound == null) return;
    // Without a working sound card it would try again in every tick.
    if (age - started < RETRY_TICKS) return;
    started = age;
    boolean sudden = !choice.loops || foeLeft > 0 || mc.isPaused();
    track = new Track(choice.sound, choice.loops, sudden ? 0 : SLOW);
    if (jingleLeft > 0) track.fade(underJingle, 1);
    mc.getSoundManager().play(track);

    if (choice.sound == ModSounds.VICTORY.get()) won = false;
    else if (choice.sound == ModSounds.FALLEN.get()) mourned = true;
    else if (!choice.loops) {
      rest = Mth.nextInt(RANDOM, SHORT_REST, LONG_REST);
    }
  }

  @SubscribeEvent
  static void onSound(PlaySoundEvent event) {
    if (event.getOriginalSound() instanceof Track) return;
    var id = event.getOriginalSound().getLocation();
    if (
      !id.getNamespace().equals(FallenCrowns.MOD_ID) ||
      !id.getPath().startsWith("jingle.")
    ) return;
    int seconds = switch (id.getPath()) {
      case "jingle.victory" -> 20;
      case "jingle.inn" -> 12;
      case "jingle.chapter" -> 11;
      default -> 4;
    };
    jingleLeft = Math.max(jingleLeft, seconds * 20);
    underJingle = seconds > 4 ? 0 : 0.35F;
    if (track != null) track.fade(underJingle, FAST);
  }

  @SubscribeEvent
  static void onSelect(SelectMusicEvent event) {
    if (!ClientSettings.SPEC.isLoaded() || !ClientSettings.MUSIC.get()) return;
    isTaken = isActive(event.getPlayingMusic());
    if (event.getOriginalMusic() == Musics.MENU) event.setMusic(TITLE);
    else if (isStrict || (hush > 0 && !isTaken)) {
      event.setMusic(null);
    }
  }

  // A new body doesn't stand in the castle anymore.
  @SubscribeEvent
  static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
    surroundings = Surroundings.WILD;
  }

  private MusicDirector() {}
}
