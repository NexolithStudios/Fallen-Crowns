package com.nexolith.fallencrowns.story;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What a step of a tale asks for. */
public enum Goal implements StringRepresentable {
  TALK, // to somebody
  BRING, // something to somebody
  VISIT, // a place
  SLAY, // creatures
  CROWN, // the one of a realm, claimed
  OWN, // carry something
  DEED, // whatever Tales.deed is told about
  KNOW, // creatures in the journal
  PAGES; // lost pages in the journal

  static final Codec<Goal> CODEC = StringRepresentable.fromEnum(Goal::values);

  @Override
  public String getSerializedName() {
    return name().toLowerCase(Locale.ROOT);
  }
}
