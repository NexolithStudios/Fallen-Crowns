package com.nexolith.fallencrowns.sound;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.world.land.Land;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything you can hear. sounds.json says which files belong to a name. */
public final class ModSounds {

  public static final DeferredRegister<SoundEvent> SOUNDS =
    DeferredRegister.create(Registries.SOUND_EVENT, FallenCrowns.MOD_ID);

  // ---- fighting ----

  public static final DeferredHolder<SoundEvent, SoundEvent> SWING = add(
    "combat.swing"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SWING_HEAVY = add(
    "combat.swing_heavy"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> HIT = add(
    "combat.hit"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> HIT_HEAVY = add(
    "combat.hit_heavy"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CRIT = add(
    "combat.crit"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK = add(
    "combat.block"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> PARRY = add(
    "combat.parry"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> GUARD_BREAK = add(
    "combat.guard_break"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> STAGGER = add(
    "combat.stagger"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> DODGE = add(
    "combat.dodge"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> BOW = add(
    "combat.bow"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CHARGED = add(
    "combat.ready"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> ERUPTION = add(
    "eruption"
  );

  // ---- bosses, creatures and mounts ----

  public static final DeferredHolder<SoundEvent, SoundEvent> ROAR = far(
    "boss.roar",
    64
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> RISE = far(
    "boss.rise",
    48
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SLAM = far(
    "boss.slam",
    48
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FALL = far(
    "boss.fall",
    64
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> HORN = far(
    "boss.horn",
    64
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> HEAVY_STEP = add(
    "mob.step_heavy"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> HOWL = far(
    "mob.howl",
    48
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FLAP = add(
    "mount.flap"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> BREATH = far(
    "mount.breath",
    40
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> WHISTLE = far(
    "mount.whistle",
    48
  );

  // ---- things ----

  public static final DeferredHolder<SoundEvent, SoundEvent> COIN = add(
    "item.coin"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SIP = add(
    "item.sip"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FILL = add(
    "item.fill"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> BOIL = add(
    "item.boil"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> PAGE = add(
    "item.page"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CROWN = add(
    "item.crown"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> RELIC = add(
    "item.relic"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FIND = add(
    "loot.find"
  );

  // ---- the world ----

  public static final DeferredHolder<SoundEvent, SoundEvent> GATE_OPEN = far(
    "gate.open",
    40
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> GATE_CLOSE = far(
    "gate.close",
    48
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CHEST_OPEN = add(
    "world.chest_open"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CHEST_CLOSE = add(
    "world.chest_close"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> UNLOCK = add(
    "world.unlock"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SPIKES_OUT = add(
    "world.spikes_out"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SPIKES_IN = add(
    "world.spikes_in"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> WAYSTONE = add(
    "world.waystone"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> TRAVEL = add(
    "world.travel"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_START = add(
    "world.altar_start"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_DONE = add(
    "world.altar_done"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FORGE = add(
    "world.forge"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> IGNITE = add(
    "world.ignite"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CROWN_SET = add(
    "world.crown_set"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL = far(
    "world.portal",
    48
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> GRAVE = add(
    "world.grave"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> ALARM = far(
    "world.alarm",
    64
  );

  /** One of the eight lights. Together they play the melody of the mod. */
  public static final DeferredHolder<SoundEvent, SoundEvent> LIGHT = add(
    "world.light"
  );

  // ---- you ----

  public static final DeferredHolder<SoundEvent, SoundEvent> TOAST = add(
    "ui.toast"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> HEART = add(
    "body.heart"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SHIVER = add(
    "body.shiver"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> PANT = add(
    "body.breath"
  );

  // ---- a few bars for big moments ----

  public static final DeferredHolder<SoundEvent, SoundEvent> VICTORY = add(
    "jingle.victory"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> DOOM = add(
    "jingle.doom"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FALLEN = add(
    "jingle.fallen"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CHAPTER = add(
    "jingle.chapter"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> LEVEL = add(
    "jingle.level"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> SKILL = add(
    "jingle.skill"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> QUEST = add(
    "jingle.quest"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> TORN_PAGE = add(
    "jingle.page"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> INN = add(
    "jingle.inn"
  );

  // ---- music ----

  public static final DeferredHolder<SoundEvent, SoundEvent> TITLE_MUSIC = add(
    "music.title"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> TOWN_MUSIC = add(
    "music.crownrest"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> CASTLE_MUSIC = add(
    "music.castle"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> STORY_MUSIC = add(
    "music.story"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> BATTLE_MUSIC = add(
    "music.battle"
  );
  public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_KING_MUSIC =
    add("music.first_king");

  private static final Map<
    Realm,
    DeferredHolder<SoundEvent, SoundEvent>
  > CASTS = each(Realm.class, realm -> "magic." + realm.id + ".cast");
  private static final Map<Realm, DeferredHolder<SoundEvent, SoundEvent>> HITS =
    each(Realm.class, realm -> "magic." + realm.id + ".hit");
  private static final Map<
    Realm,
    DeferredHolder<SoundEvent, SoundEvent>
  > BOSS_MUSIC = each(Realm.class, realm -> "music." + realm.id);
  private static final Map<
    Land,
    DeferredHolder<SoundEvent, SoundEvent>
  > LAND_MUSIC = new EnumMap<>(Land.class);

  // Fire and storm share their music, and so do the beach and the reef.
  static {
    for (Land land : Land.values()) {
      String name = land.biome.location().getPath();
      add("air." + name);
      if (land != Land.ASHEN_WASTES && land != Land.PALM_SHORE) {
        LAND_MUSIC.put(land, add("music." + name));
      }
    }
    LAND_MUSIC.put(Land.ASHEN_WASTES, LAND_MUSIC.get(Land.STORMREACH));
    LAND_MUSIC.put(Land.PALM_SHORE, LAND_MUSIC.get(Land.PEARL_REEF));
    add("air.crownfall");
    Voice.init();
  }

  /** The eight notes of the main theme, as pitches: D E F A G F E D. */
  private static final int[] MELODY = { 0, 2, 3, 7, 5, 3, 2, 12 };

  /** The pitch of a light, from 0 to 7. */
  public static float note(int light) {
    return (float) Math.pow(
      2,
      MELODY[Math.floorMod(light, MELODY.length)] / 12.0
    );
  }

  public static SoundEvent cast(Realm realm) {
    return CASTS.get(realm).get();
  }

  public static SoundEvent hit(Realm realm) {
    return HITS.get(realm).get();
  }

  public static DeferredHolder<SoundEvent, SoundEvent> bossMusic(Realm realm) {
    return BOSS_MUSIC.get(realm);
  }

  public static DeferredHolder<SoundEvent, SoundEvent> landMusic(Land land) {
    return LAND_MUSIC.get(land);
  }

  static DeferredHolder<SoundEvent, SoundEvent> add(String name) {
    return SOUNDS.register(name, SoundEvent::createVariableRangeEvent);
  }

  /** Carries further than the usual 16 blocks. */
  private static DeferredHolder<SoundEvent, SoundEvent> far(
    String name,
    int blocks
  ) {
    return SOUNDS.register(name, id ->
      SoundEvent.createFixedRangeEvent(id, blocks)
    );
  }

  private static <E extends Enum<E>> Map<
    E,
    DeferredHolder<SoundEvent, SoundEvent>
  > each(Class<E> type, Function<E, String> name) {
    Map<E, DeferredHolder<SoundEvent, SoundEvent>> all = new EnumMap<>(type);
    for (E one : type.getEnumConstants()) all.put(one, add(name.apply(one)));
    return all;
  }

  private ModSounds() {}
}
