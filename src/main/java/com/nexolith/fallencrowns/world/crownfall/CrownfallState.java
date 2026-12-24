package com.nexolith.fallencrowns.world.crownfall;

import com.nexolith.fallencrowns.entity.FirstKing;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** The king of this visit. Every new visit gets a new one. */
final class CrownfallState extends SavedData {

  private static final SavedData.Factory<CrownfallState> FACTORY =
    new SavedData.Factory<>(CrownfallState::new, CrownfallState::load);

  @Nullable
  private UUID king;

  static CrownfallState of(ServerLevel level) {
    return level
      .getDataStorage()
      .computeIfAbsent(FACTORY, "fallencrowns_crownfall");
  }

  boolean needsKing() {
    return king == null;
  }

  boolean isKing(FirstKing other) {
    return other.getUUID().equals(king);
  }

  void startOver() {
    king = null;
    setDirty();
  }

  void setKing(FirstKing king) {
    this.king = king.getUUID();
    setDirty();
  }

  private static CrownfallState load(
    CompoundTag tag,
    HolderLookup.Provider lookup
  ) {
    CrownfallState state = new CrownfallState();
    if (tag.hasUUID("King")) state.king = tag.getUUID("King");
    return state;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
    if (king != null) tag.putUUID("King", king);
    return tag;
  }
}
