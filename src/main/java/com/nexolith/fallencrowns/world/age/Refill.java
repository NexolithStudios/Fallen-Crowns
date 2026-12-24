package com.nexolith.fallencrowns.world.age;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.block.BossGateBlock;
import com.nexolith.fallencrowns.block.entity.BossGateBlockEntity;
import com.nexolith.fallencrowns.block.entity.RealmChestBlockEntity;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.mixin.TemplateAccessor;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.skill.HeroXp;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * In a new age a castle fills again as soon as somebody comes near: its
 * creatures and its boss stand where they stood on the first day, the chests
 * are full and locked, and the gate is shut. It happens chunk by chunk, because
 * a castle is bigger than what is loaded.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Refill extends SavedData {

  private static final int CHECK_EVERY = 20;
  private static final int CHUNKS = 3;

  private static final SavedData.Factory<Refill> FACTORY =
    new SavedData.Factory<>(Refill::new, Refill::load);

  private static final int REMEMBERED = 4096;

  /** For every chunk with a piece of a castle: the age it was filled in. */
  private final Long2IntOpenHashMap filled = new Long2IntOpenHashMap();

  /** Chunks without one, so that we don't look at them every second. */
  private final LongOpenHashSet empty = new LongOpenHashSet();

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (
      !(event.getEntity() instanceof ServerPlayer player) ||
      (player.tickCount + player.getId()) % CHECK_EVERY != 0 ||
      player.isSpectator()
    ) return;
    ServerLevel level = player.serverLevel();
    int age = WorldAge.of(level);
    if (age == 0) return;
    Refill refill = level
      .getDataStorage()
      .computeIfAbsent(FACTORY, "fallencrowns_refill");
    ChunkPos.rangeClosed(player.chunkPosition(), CHUNKS)
      .filter(
        chunk ->
          refill.filled.get(chunk.toLong()) < age &&
          !refill.empty.contains(chunk.toLong())
      )
      .filter(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()))
      .forEach(chunk -> refill.fill(level, chunk, age));
  }

  private void fill(ServerLevel level, ChunkPos chunk, int age) {
    Registry<Structure> structures = level
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE);
    List<StructureStart> starts = level
      .structureManager()
      .startsForStructure(chunk, structure ->
        structures.wrapAsHolder(structure).is(HeroXp.PLACES)
      );
    if (starts.isEmpty()) {
      if (empty.size() > REMEMBERED) empty.clear();
      empty.add(chunk.toLong());
      return;
    }
    filled.put(chunk.toLong(), age);
    setDirty();
    for (StructureStart start : starts) {
      // The template has the name of its structure.
      ResourceLocation id = structures.getKey(start.getStructure());
      Optional<StructureTemplate> template = level
        .getStructureManager()
        .get(id);
      for (StructurePiece piece : start.getPieces()) {
        if (piece instanceof PoolElementStructurePiece castle) {
          template.ifPresent(plan -> bringBack(level, chunk, plan, castle));
        }
      }
    }
    for (BlockEntity block : List.copyOf(
      level.getChunk(chunk.x, chunk.z).getBlockEntities().values()
    )) {
      if (block instanceof RealmChestBlockEntity chest) chest.refill();
      else if (block instanceof BossGateBlockEntity) {
        BossGateBlock.shut(level, block.getBlockPos());
      }
    }
  }

  private static void bringBack(
    ServerLevel level,
    ChunkPos chunk,
    StructureTemplate plan,
    PoolElementStructurePiece castle
  ) {
    for (StructureTemplate.StructureEntityInfo info : (
      (TemplateAccessor) plan
    ).entities()) {
      Vec3 pos = StructureTemplate.transform(
        info.pos,
        Mirror.NONE,
        castle.getRotation(),
        BlockPos.ZERO
      ).add(Vec3.atLowerCornerOf(castle.getPosition()));
      if (!chunk.equals(new ChunkPos(BlockPos.containing(pos)))) continue;
      Entity entity = EntityType.create(info.nbt.copy(), level).orElse(null);
      if (
        !(entity instanceof RealmMob || entity instanceof Dragon) ||
        isThere(level, (Mob) entity, pos, castle.getBoundingBox())
      ) continue;
      Mob mob = (Mob) entity;
      float yaw = mob.rotate(castle.getRotation());
      mob.moveTo(pos.x, pos.y, pos.z, yaw, mob.getXRot());
      mob.setYBodyRot(yaw);
      mob.setYHeadRot(yaw);
      mob.finalizeSpawn(
        level,
        level.getCurrentDifficultyAt(mob.blockPosition()),
        MobSpawnType.STRUCTURE,
        null
      );
      level.addFreshEntity(mob);
    }
  }

  // Bosses walk around, soldiers stay close to their post.
  private static boolean isThere(
    ServerLevel level,
    Mob mob,
    Vec3 post,
    BoundingBox castle
  ) {
    boolean only =
      !(mob instanceof RealmMob soldier) ||
      soldier.kind().rank != MobKind.Rank.MOB;
    AABB area = only ? AABB.of(castle) : new AABB(post, post).inflate(6);
    return !level
      .getEntitiesOfClass(
        Mob.class,
        area,
        other ->
          other.isAlive() &&
          other.getType() == mob.getType() &&
          !(other instanceof Dragon dragon && dragon.isTame())
      )
      .isEmpty();
  }

  private static Refill load(CompoundTag tag, HolderLookup.Provider lookup) {
    Refill refill = new Refill();
    for (Tag saved : tag.getList("Filled", Tag.TAG_COMPOUND)) {
      CompoundTag entry = (CompoundTag) saved;
      refill.filled.put(entry.getLong("Chunk"), entry.getInt("Age"));
    }
    return refill;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
    ListTag list = new ListTag();
    filled.forEach((chunk, age) -> {
      CompoundTag entry = new CompoundTag();
      entry.putLong("Chunk", chunk);
      entry.putInt("Age", age);
      list.add(entry);
    });
    tag.put("Filled", list);
    return tag;
  }
}
