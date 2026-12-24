package com.nexolith.fallencrowns.world.age;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.skill.HeroXp;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Castles whose ruler is gone until the next age. Nobody gets sent there. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class EmptyThrones extends SavedData {

  private static final SavedData.Factory<EmptyThrones> FACTORY =
    new SavedData.Factory<>(EmptyThrones::new, EmptyThrones::load);

  /** The middle of a castle, and the age after the one it was emptied in. */
  private final Long2IntOpenHashMap castles = new Long2IntOpenHashMap();

  private static EmptyThrones of(ServerLevel level) {
    return level
      .getDataStorage()
      .computeIfAbsent(FACTORY, "fallencrowns_empty_thrones");
  }

  public static boolean isAt(ServerLevel level, BlockPos middle) {
    return of(level).castles.get(middle.asLong()) > WorldAge.of(level);
  }

  @SubscribeEvent
  static void onDeath(LivingDeathEvent event) {
    if (
      !(event.getEntity() instanceof RealmMob ruler) ||
      !ruler.kind().isBoss() ||
      !(ruler.level() instanceof ServerLevel level)
    ) return;
    StructureStart castle = level
      .structureManager()
      .getStructureWithPieceAt(ruler.blockPosition(), HeroXp.PLACES);
    if (!castle.isValid()) return;
    EmptyThrones thrones = of(level);
    thrones.castles.put(
      castle.getBoundingBox().getCenter().asLong(),
      WorldAge.of(level) + 1
    );
    thrones.setDirty();
  }

  private static EmptyThrones load(
    CompoundTag tag,
    HolderLookup.Provider lookup
  ) {
    EmptyThrones thrones = new EmptyThrones();
    for (Tag saved : tag.getList("Castles", Tag.TAG_COMPOUND)) {
      CompoundTag castle = (CompoundTag) saved;
      thrones.castles.put(castle.getLong("Middle"), castle.getInt("Until"));
    }
    return thrones;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
    ListTag list = new ListTag();
    castles.forEach((middle, until) -> {
      CompoundTag castle = new CompoundTag();
      castle.putLong("Middle", middle);
      castle.putInt("Until", until);
      list.add(castle);
    });
    tag.put("Castles", list);
    return tag;
  }
}
