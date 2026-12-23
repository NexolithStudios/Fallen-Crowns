package com.nexolith.fallencrowns.skill;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The six ways to spend skill points. Everyone can mix them. */
public enum Path {
  BLADE(0xF0705A),
  GUARDIAN(0x8FBDEB),
  RANGER(0x93CF66),
  SHADOW(0xB58CEB),
  ARCANE(0x6BD8EC),
  WILD(0xE8B45C);

  public final String id = name().toLowerCase(Locale.ROOT);
  public final int color;

  Path(int color) {
    this.color = color;
  }

  /** Its skills, from the first one to the art at the end. */
  public List<Skill> skills() {
    return Arrays.stream(Skill.values())
      .filter(skill -> skill.path == this)
      .toList();
  }

  public Component title() {
    return Component.translatable("path.fallencrowns." + id);
  }
}
