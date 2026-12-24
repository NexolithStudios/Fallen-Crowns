package com.nexolith.fallencrowns.mount;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.net.StableActionPayload;
import com.nexolith.fallencrowns.net.StablePayload;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers every tame mount, wherever it is, so that its hero can call it
 * from anywhere. One that falls in a fight wakes up here a while later.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Stables extends SavedData {

  private static final int ROOM = 12;

  private static final int RECOVERY_TICKS = 12000;
  private static final double NEARBY = 40;
  private static final SavedData.Factory<Stables> FACTORY =
    new SavedData.Factory<>(Stables::new, Stables::load);

  private final Map<UUID, List<Stall>> stalls = new HashMap<>();

  /** One mount: what it was like when we last saw it, and where it is now. */
  private static final class Stall {

    private final UUID id;
    private CompoundTag data;
    private boolean home;
    private long readyAt;
    private int version;

    private Stall(UUID id, CompoundTag data) {
      this.id = id;
      this.data = data;
    }
  }

  private static Stables of(MinecraftServer server) {
    return server
      .overworld()
      .getDataStorage()
      .computeIfAbsent(FACTORY, "fallencrowns_stables");
  }

  @Nullable
  private Stall find(@Nullable UUID owner, UUID id) {
    for (Stall stall : stalls.getOrDefault(owner, List.of())) {
      if (stall.id.equals(id)) return stall;
    }
    return null;
  }

  private static CompoundTag write(Mount mount) {
    CompoundTag tag = new CompoundTag();
    tag.putString("id", EntityType.getKey(mount.getType()).toString());
    mount.saveWithoutId(tag);
    tag.remove("Passengers");
    return tag;
  }

  // ---- what happens to them ----

  /** A new one. It counts as the last one you rode. */
  static void add(ServerPlayer hero, Mount mount) {
    Stables stables = of(hero.server);
    stables.stalls
      .computeIfAbsent(hero.getUUID(), id -> new ArrayList<>())
      .addFirst(new Stall(mount.getUUID(), write(mount)));
    stables.setDirty();
    hero.displayClientMessage(
      Component.translatable(
        "message.fallencrowns.mount.tamed",
        mount.getDisplayName()
      ),
      true
    );
  }

  /** Room for one more? It also tells the hero if there is none. */
  public static boolean hasRoom(ServerPlayer hero) {
    List<Stall> own = of(hero.server).stalls.get(hero.getUUID());
    if (own == null || own.size() < ROOM) return true;
    tell(hero, "full", ROOM);
    return false;
  }

  static void remember(Mount mount) {
    Stables stables = of(mount.getServer());
    Stall stall = stables.find(mount.getOwnerUUID(), mount.getUUID());
    if (stall == null || stall.home || stall.version != mount.version) return;
    stall.data = write(mount);
    stables.setDirty();
  }

  private static void sendHome(Mount mount) {
    Stables stables = of(mount.getServer());
    Stall stall = stables.find(mount.getOwnerUUID(), mount.getUUID());
    if (stall == null) return;
    mount.ejectPassengers();
    stall.data = write(mount);
    stall.home = true;
    stables.setDirty();
    shimmer(mount);
    mount.discard();
  }

  /** Beaten, but not gone. */
  static void fell(Mount mount) {
    Stables stables = of(mount.getServer());
    Stall stall = stables.find(mount.getOwnerUUID(), mount.getUUID());
    if (stall == null) return;
    CompoundTag data = write(mount);
    data.putFloat("Health", mount.getMaxHealth() / 2);
    data.putShort("DeathTime", (short) 0);
    data.putShort("HurtTime", (short) 0);
    data.putShort("Fire", (short) 0);
    data.putBoolean("Flying", false);
    stall.data = data;
    stall.home = true;
    stall.readyAt = mount.level().getGameTime() + RECOVERY_TICKS;
    stables.setDirty();
    if (mount.getOwner() instanceof ServerPlayer hero) {
      hero.sendSystemMessage(
        Component.translatable(
          "message.fallencrowns.mount.fell",
          mount.getDisplayName(),
          RECOVERY_TICKS / 1200
        )
      );
    }
  }

  // Whoever was called away meanwhile has no business in its old place.
  @SubscribeEvent
  static void onJoin(EntityJoinLevelEvent event) {
    if (
      !(event.getLevel() instanceof ServerLevel level) ||
      !(event.getEntity() instanceof Mount mount) ||
      !mount.isTame()
    ) return;
    Stall stall = of(level.getServer()).find(
      mount.getOwnerUUID(),
      mount.getUUID()
    );
    if (stall != null && (stall.home || stall.version != mount.version)) {
      event.setCanceled(true);
    }
  }

  // Shift flies down. It only lets you off once there is ground below.
  @SubscribeEvent
  static void onDismount(EntityMountEvent event) {
    if (
      event.isDismounting() &&
      event.getEntityBeingMounted() instanceof Mount mount &&
      event.getEntityMounting() instanceof Player rider &&
      mount.holdsOn() &&
      mount.isAlive() &&
      !mount.isRemoved() &&
      rider.isAlive() &&
      !rider.isRemoved() &&
      rider.isShiftKeyDown()
    ) event.setCanceled(true);
  }

  // ---- calling them ----

  /** The key: calls the last one, or sends it away when it's already here. */
  public static void onRequest(ServerPlayer hero, StableActionPayload payload) {
    Stables stables = of(hero.server);
    List<Stall> own = stables.stalls.getOrDefault(hero.getUUID(), List.of());
    switch (payload.action()) {
      case OPEN -> stables.show(hero);
      case WHISTLE -> {
        if (own.isEmpty()) tell(hero, "none", Component.empty());
        else stables.whistle(hero, own.getFirst());
      }
      case CALL -> {
        Stall stall = stables.find(hero.getUUID(), payload.mount());
        if (stall != null) stables.call(hero, stall);
      }
      case HOME -> {
        Stall stall = stables.find(hero.getUUID(), payload.mount());
        if (stall == null || stall.home) return;
        Mount mount = stables.loaded(hero.server, stall);
        if (mount != null) sendHome(mount);
        else {
          stall.home = true;
          stall.version++;
          stables.setDirty();
        }
        stables.show(hero);
      }
      case FREE -> {
        Stall stall = stables.find(hero.getUUID(), payload.mount());
        if (stall == null) return;
        Mount mount = stables.loaded(hero.server, stall);
        if (mount != null) {
          shimmer(mount);
          mount.ejectPassengers();
          mount.discard();
        }
        own.remove(stall);
        stables.setDirty();
        stables.show(hero);
      }
    }
  }

  private void whistle(ServerPlayer hero, Stall stall) {
    if (hero.getVehicle() instanceof Mount) return;
    Mount mount = loaded(hero.server, stall);
    boolean here =
      mount != null &&
      mount.level() == hero.level() &&
      mount.distanceTo(hero) < NEARBY / 2 &&
      mount.follows();
    if (here) sendHome(mount);
    else call(hero, stall);
  }

  @Nullable
  private Mount loaded(MinecraftServer server, Stall stall) {
    if (stall.home) return null;
    for (ServerLevel level : server.getAllLevels()) {
      if (level.getEntity(stall.id) instanceof Mount mount) return mount;
    }
    return null;
  }

  private void call(ServerPlayer hero, Stall stall) {
    ServerLevel level = hero.serverLevel();
    if (Crownfall.isHere(level)) {
      tell(hero, "afraid", name(level, stall));
      return;
    }
    long wait = stall.readyAt - level.getGameTime();
    if (stall.home && wait > 0) {
      tell(hero, "recovering", name(level, stall), 1 + wait / 1200);
      return;
    }
    level.playSound(
      null,
      hero.blockPosition(),
      ModSounds.WHISTLE.get(),
      SoundSource.PLAYERS,
      1,
      1
    );
    stalls.get(hero.getUUID()).remove(stall);
    stalls.get(hero.getUUID()).addFirst(stall);
    setDirty();

    Mount mount = loaded(hero.server, stall);
    if (mount != null) {
      mount.followAgain();
      if (mount.level() == level && mount.distanceTo(hero) < NEARBY) return;
      stall.data = write(mount);
      mount.ejectPassengers();
      mount.discard();
    }
    arrive(hero, stall);
  }

  /** Puts it into the world again, a few steps or a few wing beats away. */
  private void arrive(ServerPlayer hero, Stall stall) {
    ServerLevel level = hero.serverLevel();
    if (
      !(EntityType.loadEntityRecursive(
          stall.data,
          level,
          entity -> entity
        ) instanceof
        Mount mount)
    ) return;
    mount.followAgain();
    boolean comesFlying =
      mount.kind().flies() && level.canSeeSky(hero.blockPosition());
    Vec3 spot = comesFlying ? inTheSky(hero) : nearby(hero, mount);
    if (spot == null) {
      tell(hero, "no_room", mount.getDisplayName());
      stall.home = true;
      return;
    }
    Vec3 way = hero.position().subtract(spot);
    float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    mount.moveTo(spot.x, spot.y, spot.z, yaw, 0);
    mount.setDeltaMovement(Vec3.ZERO);
    mount.version = ++stall.version;
    stall.home = false;
    stall.readyAt = 0;
    level.addFreshEntity(mount);
    if (comesFlying) mount.flyTo(hero.position().add(0, 3, 0), true);
    shimmer(mount);
    stall.data = write(mount);
    setDirty();
  }

  @Nullable
  private static Vec3 inTheSky(ServerPlayer hero) {
    Vec3 back = Vec3.directionFromRotation(0, hero.getYRot() + 150).scale(26);
    Vec3 spot = hero.position().add(back);
    BlockPos ground = hero
      .level()
      .getHeightmapPos(
        Heightmap.Types.MOTION_BLOCKING,
        BlockPos.containing(spot)
      );
    return new Vec3(
      spot.x,
      Math.max(ground.getY() + 6, hero.getY() + 14),
      spot.z
    );
  }

  @Nullable
  private static Vec3 nearby(ServerPlayer hero, Mount mount) {
    for (int far = 7; far > 0; far -= 2) {
      for (int turn = 0; turn < 360; turn += 45) {
        Vec3 way = Vec3.directionFromRotation(0, hero.getYRot() + 135 + turn);
        BlockPos pos = BlockPos.containing(hero.position().add(way.scale(far)));
        for (int up = 3; up >= -3; up--) {
          BlockPos at = pos.above(up);
          boolean stands =
            hero.level().getBlockState(at.below()).isSolid() ||
            (mount.kind().swims() && !hero.level().getFluidState(at).isEmpty());
          if (!stands) continue;
          Vec3 spot = Vec3.atBottomCenterOf(at);
          mount.setPos(spot);
          if (hero.level().noCollision(mount)) return spot;
        }
      }
    }
    return null;
  }

  // ---- the list ----

  private void show(ServerPlayer hero) {
    ServerLevel level = hero.serverLevel();
    List<StablePayload.Entry> entries = new ArrayList<>();
    for (Stall stall : stalls.getOrDefault(hero.getUUID(), List.of())) {
      Mount mount = loaded(hero.server, stall);
      boolean near =
        mount != null && mount.level() == level && mount.distanceTo(hero) < 64;
      if (mount == null) {
        mount = (Mount) EntityType.loadEntityRecursive(
          stall.data,
          level,
          entity -> entity
        );
      }
      if (mount == null) continue;
      long wait = Math.max(0, stall.readyAt - level.getGameTime());
      entries.add(
        new StablePayload.Entry(
          stall.id,
          mount.getDisplayName(),
          mount.kind().id,
          mount instanceof Dragon dragon ? dragon.breed().ordinal() : -1,
          mount instanceof Dragon dragon ? dragon.grown() : 0,
          mount.bondLevel(),
          mount.bondProgress(),
          mount.getHealth(),
          mount.getMaxHealth(),
          mount.isSaddled(),
          stall.home
            ? StablePayload.HOME
            : near
              ? StablePayload.NEAR
              : StablePayload.AWAY,
          stall.home ? (int) wait : 0
        )
      );
    }
    PacketDistributor.sendToPlayer(hero, new StablePayload(entries));
  }

  private Component name(ServerLevel level, Stall stall) {
    return EntityType.loadEntityRecursive(
        stall.data,
        level,
        entity -> entity
      ) instanceof
      Mount mount
      ? mount.getDisplayName()
      : Component.empty();
  }

  private static void tell(ServerPlayer hero, String what, Object... parts) {
    hero.displayClientMessage(
      Component.translatable("message.fallencrowns.mount." + what, parts),
      true
    );
  }

  private static void shimmer(Mount mount) {
    if (!(mount.level() instanceof ServerLevel level)) return;
    level.sendParticles(
      ModParticles.of(
        mount instanceof Dragon dragon ? dragon.breed().realm : Realm.TIDE,
        "wisp"
      ),
      mount.getX(),
      mount.getY(0.5),
      mount.getZ(),
      40,
      mount.getBbWidth() * 0.6,
      mount.getBbHeight() * 0.4,
      mount.getBbWidth() * 0.6,
      0.04
    );
  }

  // ---- saving ----

  private static Stables load(CompoundTag tag, HolderLookup.Provider lookup) {
    Stables stables = new Stables();
    for (String owner : tag.getAllKeys()) {
      List<Stall> own = new ArrayList<>();
      for (Tag saved : tag.getList(owner, Tag.TAG_COMPOUND)) {
        CompoundTag entry = (CompoundTag) saved;
        Stall stall = new Stall(entry.getUUID("Id"), entry.getCompound("Data"));
        stall.home = entry.getBoolean("Home");
        stall.readyAt = entry.getLong("ReadyAt");
        stall.version = entry.getInt("Version");
        own.add(stall);
      }
      stables.stalls.put(UUID.fromString(owner), own);
    }
    return stables;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
    stalls.forEach((owner, own) -> {
      ListTag list = new ListTag();
      for (Stall stall : own) {
        CompoundTag entry = new CompoundTag();
        entry.putUUID("Id", stall.id);
        entry.put("Data", stall.data);
        entry.putBoolean("Home", stall.home);
        entry.putLong("ReadyAt", stall.readyAt);
        entry.putInt("Version", stall.version);
        list.add(entry);
      }
      tag.put(owner.toString(), list);
    });
    return tag;
  }
}
