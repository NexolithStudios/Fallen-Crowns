package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.block.DragonEggBlock;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.mount.DragonBreed;
import com.nexolith.fallencrowns.mount.ModMounts;
import com.nexolith.fallencrowns.mount.Stables;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.Voice;
import com.nexolith.fallencrowns.story.Tales;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Counts how long the egg has been comfortable, and for whom it hatches. */
public class DragonEggBlockEntity extends BlockEntity {

  public static final int HATCH_TICKS = 6000;

  private static final int LOOK_TICKS = 20;
  private static final double HERO_RANGE = 48;

  private int warmth;

  @Nullable
  private UUID owner;

  public DragonEggBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.DRAGON_EGG.get(), pos, state);
  }

  public void setOwner(Player player) {
    owner = player.getUUID();
    setChanged();
  }

  public boolean isOwned() {
    return owner != null;
  }

  public int percent() {
    return Math.min(100, (warmth * 100) / HATCH_TICKS);
  }

  public static void tick(
    Level level,
    BlockPos pos,
    BlockState state,
    DragonEggBlockEntity egg
  ) {
    if (egg.owner == null || level.getGameTime() % LOOK_TICKS != 0) return;
    DragonBreed breed = ((DragonEggBlock) state.getBlock()).breed;
    if (!breed.likes(level, pos)) return;
    ServerLevel world = (ServerLevel) level;
    egg.warmth = Math.min(HATCH_TICKS, egg.warmth + LOOK_TICKS);
    egg.setChanged();
    int cracks = Math.min(2, (egg.warmth * 3) / HATCH_TICKS);
    if (cracks != state.getValue(DragonEggBlock.CRACKS)) {
      level.setBlockAndUpdate(
        pos,
        state.setValue(DragonEggBlock.CRACKS, cracks)
      );
      egg.crack(world, breed, 20);
    } else if (level.random.nextInt(6) == 0) egg.crack(world, breed, 3);
    if (egg.warmth >= HATCH_TICKS) egg.hatch(world, breed);
  }

  private void crack(ServerLevel level, DragonBreed breed, int particles) {
    level.playSound(
      null,
      worldPosition,
      SoundEvents.TURTLE_EGG_CRACK,
      SoundSource.BLOCKS,
      0.8F,
      0.7F
    );
    Vec3 middle = Vec3.atCenterOf(worldPosition);
    level.sendParticles(
      ModParticles.of(breed.realm, "spark"),
      middle.x,
      middle.y,
      middle.z,
      particles,
      0.35,
      0.35,
      0.35,
      0.04
    );
  }

  // It waits for its hero if nobody is there.
  private void hatch(ServerLevel level, DragonBreed breed) {
    if (
      !(level.getPlayerByUUID(owner) instanceof ServerPlayer hero) ||
      hero.distanceToSqr(Vec3.atCenterOf(worldPosition)) >
        HERO_RANGE * HERO_RANGE
    ) return;
    if (!Stables.hasRoom(hero)) return;
    crack(level, breed, 60);
    level.removeBlock(worldPosition, false);
    level.playSound(
      null,
      worldPosition,
      SoundEvents.TURTLE_EGG_HATCH,
      SoundSource.BLOCKS,
      1.5F,
      0.6F
    );
    level.playSound(
      null,
      worldPosition,
      Voice.DRAGON.hurt.get(),
      SoundSource.NEUTRAL,
      0.7F,
      2
    );
    Dragon.hatch(level, breed, Vec3.atBottomCenterOf(worldPosition), hero);
    Heroes.award(hero, "dragon_hatched");
    Tales.meet(hero, ModMounts.DRAGON.get());
    Heroes.addXp(hero, 150);
  }

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    tag.putInt("Warmth", warmth);
    if (owner != null) tag.putUUID("Owner", owner);
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    warmth = tag.getInt("Warmth");
    owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
  }
}
