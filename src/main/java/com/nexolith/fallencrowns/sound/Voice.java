package com.nexolith.fallencrowns.sound;

import com.nexolith.fallencrowns.Realm;
import java.util.Locale;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** What a creature sounds like: when it is near, when it is hit and when it dies. */
public enum Voice {
  UNDEAD,
  FIRE,
  DROWNED,
  BEAST,
  INSECT,
  WRAITH,
  THORN,
  STORM,
  VOID,
  DRAGON,
  GRYPHON,
  ELK;

  public final DeferredHolder<SoundEvent, SoundEvent> ambient = add("ambient");
  public final DeferredHolder<SoundEvent, SoundEvent> hurt = add("hurt");
  public final DeferredHolder<SoundEvent, SoundEvent> death = add("death");

  /** Most creatures of a realm sound like this. */
  public static Voice of(Realm realm) {
    return switch (realm) {
      case HOLD, SUN -> UNDEAD;
      case EMBER -> FIRE;
      case TIDE -> DROWNED;
      case FROST -> WRAITH;
      case BRIAR -> THORN;
      case STORM -> STORM;
      case VOID -> VOID;
    };
  }

  private DeferredHolder<SoundEvent, SoundEvent> add(String when) {
    return ModSounds.add("mob." + name().toLowerCase(Locale.ROOT) + "." + when);
  }

  /** Loads this class, so that everything is known in time. */
  static void init() {}
}
