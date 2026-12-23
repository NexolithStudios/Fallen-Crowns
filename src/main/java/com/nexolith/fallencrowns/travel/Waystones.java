package com.nexolith.fallencrowns.travel;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.WaystoneBlock;
import com.nexolith.fallencrowns.net.TravelPayload;
import com.nexolith.fallencrowns.net.WaystonesPayload;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.skill.HeroXp;
import com.nexolith.fallencrowns.skill.Heroes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Remembers which waystones a player has touched and carries them there. */
public final class Waystones {

  private static final int FIRST_TOUCH_XP = 15;
  private static final int FIGHT_TICKS = 100;
  private static final double REACH = 8;

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<List<Waystone>>
  > KNOWN = ATTACHMENTS.register("waystones", () ->
    AttachmentType.<List<Waystone>>builder(() -> List.of())
      .serialize(Waystone.LIST_CODEC)
      .copyOnDeath()
      .sync((owner, player) -> owner == player, Waystone.LIST_STREAM)
      .build()
  );

  public static List<Waystone> of(Player player) {
    return player.getData(KNOWN);
  }

  /** The first touch wakes the stone up, every other one opens the map. */
  public static void touch(ServerPlayer player, BlockPos pos) {
    ServerLevel level = player.serverLevel();
    if (find(player, pos) >= 0) {
      PacketDistributor.sendToPlayer(player, new WaystonesPayload(pos));
      return;
    }
    Component name = name(level, pos);
    List<Waystone> known = new ArrayList<>(of(player));
    known.add(new Waystone(level.dimension(), pos, name));
    player.setData(KNOWN, List.copyOf(known));

    level.setBlockAndUpdate(
      pos,
      level.getBlockState(pos).setValue(BlockStateProperties.LIT, true)
    );
    level.playSound(
      null,
      pos,
      SoundEvents.BEACON_ACTIVATE,
      SoundSource.BLOCKS,
      1,
      1.3F
    );
    glow(level, Vec3.atCenterOf(pos));
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.waystone.touched", name),
      true
    );
    Heroes.addXp(player, FIRST_TOUCH_XP);
    Heroes.award(player, "waystone");
  }

  /** Everyone may call a stone what they like. */
  public static boolean rename(
    ServerPlayer player,
    BlockPos pos,
    Component name
  ) {
    int index = find(player, pos);
    if (index < 0) return false;
    List<Waystone> known = new ArrayList<>(of(player));
    known.set(index, new Waystone(player.level().dimension(), pos, name));
    player.setData(KNOWN, List.copyOf(known));
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.waystone.named", name),
      true
    );
    return true;
  }

  public static void onRequest(ServerPlayer player, TravelPayload payload) {
    Waystone goal = of(player)
      .stream()
      .filter(stone -> stone.isAt(payload.dimension(), payload.pos()))
      .findFirst()
      .orElse(null);
    if (
      goal == null ||
      find(player, payload.from()) < 0 ||
      !isWaystone(player.serverLevel(), payload.from()) ||
      player.distanceToSqr(Vec3.atCenterOf(payload.from())) > REACH * REACH
    ) return;
    if (isFighting(player)) {
      tell(player, "fighting", Component.empty());
      return;
    }
    ServerLevel level = player.server.getLevel(goal.dimension());
    if (level == null || !isWaystone(level, goal.pos())) {
      List<Waystone> known = new ArrayList<>(of(player));
      known.remove(goal);
      player.setData(KNOWN, List.copyOf(known));
      tell(player, "gone", goal.name());
      return;
    }
    travel(player, level, goal);
  }

  private static void travel(
    ServerPlayer player,
    ServerLevel level,
    Waystone goal
  ) {
    depart(player.serverLevel(), player.position());
    Vec3 spot = arrival(level, goal.pos());
    Vec3 look = Vec3.atCenterOf(goal.pos()).subtract(spot);
    float yaw = (float) Math.toDegrees(Math.atan2(look.x, -look.z));
    player.stopRiding();
    player.teleportTo(level, spot.x, spot.y, spot.z, yaw, 0);
    player.resetFallDistance();
    player.addEffect(
      new MobEffectInstance(MobEffects.BLINDNESS, 25, 0, false, false)
    );
    depart(level, spot);
    tell(player, "arrived", goal.name());
  }

  private static void depart(ServerLevel level, Vec3 pos) {
    level.playSound(
      null,
      pos.x,
      pos.y,
      pos.z,
      SoundEvents.ILLUSIONER_MIRROR_MOVE,
      SoundSource.PLAYERS,
      1,
      0.8F
    );
    glow(level, pos.add(0, 1, 0));
  }

  private static void glow(ServerLevel level, Vec3 pos) {
    level.sendParticles(
      ModParticles.of(Realm.TIDE, "wisp"),
      pos.x,
      pos.y,
      pos.z,
      30,
      0.5,
      0.9,
      0.5,
      0.05
    );
  }

  /** In front of the stone if there is room, otherwise next to it. */
  private static Vec3 arrival(ServerLevel level, BlockPos pos) {
    Direction front = level.getBlockState(pos).getValue(WaystoneBlock.FACING);
    for (int up : new int[] { 0, 1, -1, 2, -2 }) {
      Direction side = front;
      for (int i = 0; i < 4; i++) {
        Vec3 spot = DismountHelper.findSafeDismountLocation(
          EntityType.PLAYER,
          level,
          pos.relative(side).above(up),
          true
        );
        if (spot != null) return spot;
        side = side.getClockWise();
      }
    }
    return Vec3.atBottomCenterOf(pos.above(2));
  }

  private static boolean isFighting(ServerPlayer player) {
    return (
      player.getLastHurtByMob() != null &&
      player.tickCount - player.getLastHurtByMobTimestamp() < FIGHT_TICKS
    );
  }

  private static boolean isWaystone(ServerLevel level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    return state.getBlock() instanceof WaystoneBlock;
  }

  private static int find(Player player, BlockPos pos) {
    List<Waystone> known = of(player);
    for (int i = 0; i < known.size(); i++) {
      if (known.get(i).isAt(player.level().dimension(), pos)) return i;
    }
    return -1;
  }

  /** Called after the place it stands in, or after the land around it. */
  private static Component name(ServerLevel level, BlockPos pos) {
    Component land = Component.translatable(
      level
        .getBiome(pos)
        .unwrapKey()
        .map(biome -> biome.location().toLanguageKey("biome"))
        .orElse("biome.minecraft.plains")
    );
    StructureStart start = level
      .structureManager()
      .getStructureWithPieceAt(pos, HeroXp.PLACES);
    if (!start.isValid()) {
      return Component.translatable("gui.fallencrowns.waystones.wild", land);
    }
    ResourceLocation id = level
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE)
      .getKey(start.getStructure());
    Component place = Component.translatable(id.toLanguageKey("structure"));
    return HeroXp.isGreat(id)
      ? place
      : Component.translatable("gui.fallencrowns.waystones.at", place, land);
  }

  private static void tell(ServerPlayer player, String what, Component name) {
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.waystone." + what, name),
      true
    );
  }

  private Waystones() {}
}
