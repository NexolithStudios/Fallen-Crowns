package com.nexolith.fallencrowns.client.music;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** A piece of music that fades in and out. */
final class Track extends AbstractTickableSoundInstance {

  final SoundEvent sound;
  private float goal = 1;
  private float step;
  private boolean leaving;

  Track(SoundEvent sound, boolean loops, int fadeIn) {
    super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
    this.sound = sound;
    looping = loops;
    delay = 0;
    relative = true;
    attenuation = Attenuation.NONE;
    volume = fadeIn == 0 ? 1 : 0;
    step = fadeIn == 0 ? 1 : 1F / fadeIn;
  }

  boolean isLoop() {
    return looping;
  }

  /** Slides to this volume within so many ticks. */
  void fade(float goal, int ticks) {
    if (leaving) return;
    this.goal = goal;
    step = 1F / Math.max(1, ticks);
  }

  void leave(int ticks) {
    fade(0, ticks);
    leaving = true;
  }

  @Override
  public void tick() {
    volume = Mth.approach(volume, goal, step);
    if (leaving && volume == 0) stop();
  }

  // It may start with nothing and then get louder.
  @Override
  public boolean canStartSilent() {
    return true;
  }
}
