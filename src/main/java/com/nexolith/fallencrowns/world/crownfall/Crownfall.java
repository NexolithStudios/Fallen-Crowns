package com.nexolith.fallencrowns.world.crownfall;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.FirstKing;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.skill.Heroes;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The world behind the crown gate: nothing but a giant crown in the void, with
 * the First King on his throne. See CrownGateBlock for the way in.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Crownfall {

  public static final ResourceKey<Level> LEVEL = ResourceKey.create(
    Registries.DIMENSION,
    FallenCrowns.id("crownfall")
  );

  // The crown always stands at the same place, see last_crown.json.
  public static final Vec3 CENTER = new Vec3(8.5, 101, -16.5);
  public static final double RADIUS = 28;
  private static final Vec3 SEAT = new Vec3(8.5, 101, -28.5);
  private static final Vec3 ARRIVAL = new Vec3(8.5, 101, 67.5);

  private static final BlockPos CORNER = new BlockPos(-34, 74, -63);

  /** Graves wait where you arrive, not next to the king. */
  public static final BlockPos GRAVES = new BlockPos(5, 101, 66);

  private static final int DEPTH = 72;
  private static final float FALL_DAMAGE = 8;

  /** The gate a hero came through. */
  private record WayBack(GlobalPos pos, float yaw) {
    static final Codec<WayBack> CODEC = RecordCodecBuilder.create(instance ->
      instance
        .group(
          GlobalPos.CODEC.fieldOf("pos").forGetter(WayBack::pos),
          Codec.FLOAT.fieldOf("yaw").forGetter(WayBack::yaw)
        )
        .apply(instance, WayBack::new)
    );
  }

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<WayBack>
  > WAY_BACK = ATTACHMENTS.register("way_back", () ->
    AttachmentType.builder(() ->
      new WayBack(GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO), 0)
    )
      .serialize(WayBack.CODEC)
      .copyOnDeath()
      .build()
  );

  public static boolean isHere(LevelAccessor level) {
    return level instanceof Level here && here.dimension() == LEVEL;
  }

  // ---- in and out ----

  @Nullable
  public static DimensionTransition enter(
    ServerPlayer hero,
    BlockPos gate,
    Direction front
  ) {
    ServerLevel level = hero.server.getLevel(LEVEL);
    if (level == null) return null;
    hero.setData(
      WAY_BACK,
      new WayBack(
        GlobalPos.of(hero.level().dimension(), gate.relative(front, 2)),
        front.toYRot()
      )
    );
    if (level.isEmptyBlock(BlockPos.containing(ARRIVAL).below())) build(level);
    if (level.players().isEmpty()) CrownfallState.of(level).startOver();
    Heroes.award(hero, "crownfall");
    return new DimensionTransition(
      level,
      ARRIVAL,
      Vec3.ZERO,
      180,
      0,
      DimensionTransition.PLAY_PORTAL_SOUND.then(
        DimensionTransition.PLACE_PORTAL_TICKET
      )
    );
  }

  // Worlds without structures still need something to stand on.
  private static void build(ServerLevel level) {
    level
      .getStructureManager()
      .get(FallenCrowns.id("last_crown"))
      .ifPresent(crown ->
        crown.placeInWorld(
          level,
          CORNER,
          CORNER,
          new StructurePlaceSettings(),
          level.random,
          Block.UPDATE_CLIENTS
        )
      );
  }

  public static DimensionTransition leave(ServerPlayer hero) {
    MinecraftServer server = hero.server;
    ServerLevel level = server.overworld();
    BlockPos pos = level.getSharedSpawnPos();
    float yaw = 0;
    if (hero.hasData(WAY_BACK)) {
      WayBack back = hero.getData(WAY_BACK);
      ServerLevel home = server.getLevel(back.pos.dimension());
      if (home != null) {
        level = home;
        pos = back.pos.pos();
        yaw = back.yaw;
      }
    }
    return new DimensionTransition(
      level,
      pos.getBottomCenter(),
      Vec3.ZERO,
      yaw,
      0,
      DimensionTransition.PLAY_PORTAL_SOUND.then(
        DimensionTransition.PLACE_PORTAL_TICKET
      )
    );
  }

  // ---- while somebody is here ----

  @SubscribeEvent
  static void onTick(LevelTickEvent.Post event) {
    if (
      !(event.getLevel() instanceof ServerLevel level) ||
      !isHere(level) ||
      level.getGameTime() % 10 != 0
    ) return;
    for (ServerPlayer player : List.copyOf(level.players())) {
      if (player.getY() < DEPTH && player.isAlive()) {
        pullBack(player);
        player.hurt(level.damageSources().fellOutOfWorld(), FALL_DAMAGE);
      }
    }
    if (!level.players().isEmpty()) seatTheKing(level);
  }

  /** Nobody falls out of this world, but it hurts. */
  public static void pullBack(Entity fallen) {
    Vec3 out = fallen.position().subtract(CENTER).multiply(1, 0, 1);
    Vec3 back =
      out.length() < RADIUS + 16
        ? CENTER.add(out.normalize().scale(RADIUS - 6))
        : new Vec3(
            CENTER.x,
            CENTER.y,
            Mth.clamp(fallen.getZ(), CENTER.z + RADIUS + 4, ARRIVAL.z)
          );
    fallen.teleportTo(back.x, back.y, back.z);
    fallen.setDeltaMovement(Vec3.ZERO);
    fallen.resetFallDistance();
  }

  // One king at a time, and always on his throne when the first hero arrives.
  private static void seatTheKing(ServerLevel level) {
    BlockPos seat = BlockPos.containing(SEAT);
    if (
      !level.isPositionEntityTicking(seat) ||
      !level.areEntitiesLoaded(ChunkPos.asLong(seat))
    ) return;
    CrownfallState state = CrownfallState.of(level);
    if (!state.needsKing()) return;
    level
      .getEntities(EntityTypeTest.forClass(FirstKing.class), king -> true)
      .forEach(Entity::discard);
    if (ModEntities.mob("first_king").create(level) instanceof FirstKing king) {
      king.moveTo(SEAT.x, SEAT.y, SEAT.z, 0, 0);
      king.setDormant();
      level.addFreshEntity(king);
      state.setKing(king);
    }
  }

  // A king whose fight was never finished doesn't wait for the next visit.
  @SubscribeEvent
  static void onJoin(EntityJoinLevelEvent event) {
    if (
      event.loadedFromDisk() &&
      event.getLevel() instanceof ServerLevel level &&
      isHere(level) &&
      event.getEntity() instanceof FirstKing king &&
      !CrownfallState.of(level).isKing(king)
    ) event.setCanceled(true);
  }

  // ---- nobody changes the crown ----

  private static boolean isProtected(LevelAccessor level, Entity who) {
    return (
      isHere(level) && !(who instanceof Player player && player.isCreative())
    );
  }

  @SubscribeEvent
  static void onBreak(BlockEvent.BreakEvent event) {
    if (isProtected(event.getLevel(), event.getPlayer())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  static void onPlace(BlockEvent.EntityPlaceEvent event) {
    if (isProtected(event.getLevel(), event.getEntity())) {
      event.setCanceled(true);
    }
  }

  @SubscribeEvent
  static void onBucket(PlayerInteractEvent.RightClickItem event) {
    if (
      event.getItemStack().getItem() instanceof BucketItem &&
      isProtected(event.getLevel(), event.getEntity())
    ) event.setCanceled(true);
  }

  @SubscribeEvent
  static void onExplosion(ExplosionEvent.Detonate event) {
    if (isHere(event.getLevel())) event.getAffectedBlocks().clear();
  }

  private Crownfall() {}
}
