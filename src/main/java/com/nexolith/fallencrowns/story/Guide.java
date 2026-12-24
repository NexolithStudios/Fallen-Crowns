package com.nexolith.fallencrowns.story;

import com.mojang.serialization.Codec;
import com.nexolith.fallencrowns.net.GoalPayload;
import com.nexolith.fallencrowns.world.age.EmptyThrones;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Knows the way. To find a place in a new world takes seconds, so that happens
 * in the background while the hero is still listening.
 */
final class Guide {

  private static final int REACH = 40; // cells of a structure's own grid
  private static final int TRIES = 48;

  /** All cells around the hero's own one, the closest first. */
  private static final List<ChunkPos> CELLS = cells();

  private static final Codec<Map<ResourceLocation, GlobalPos>> CODEC =
    Codec.unboundedMap(ResourceLocation.CODEC, GlobalPos.CODEC);

  /** The places a hero is on the way to. */
  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Map<ResourceLocation, GlobalPos>>
  > SPOTS = Tales.ATTACHMENTS.register("spots", () ->
    AttachmentType.<Map<ResourceLocation, GlobalPos>>builder(() -> Map.of())
      .serialize(CODEC)
      .copyOnDeath()
      .build()
  );

  // Only used on the server's own thread.
  private static final Map<UUID, ResourceLocation> LOOKING = new HashMap<>();
  private static final Map<ServerPlayer, Set<ResourceLocation>> NOWHERE =
    new WeakHashMap<>();
  private static final Map<ServerPlayer, GoalPayload> SENT =
    new WeakHashMap<>();

  static void init() {}

  private static List<ChunkPos> cells() {
    List<ChunkPos> cells = new ArrayList<>();
    for (int x = -REACH; x <= REACH; x++) {
      for (int z = -REACH; z <= REACH; z++) cells.add(new ChunkPos(x, z));
    }
    cells.sort(
      Comparator.comparingInt(cell -> cell.x * cell.x + cell.z * cell.z)
    );
    return List.copyOf(cells);
  }

  /** Points the arrow to where the followed tale goes on. */
  static void follow(ServerPlayer player) {
    GoalPayload goal = Tales.of(player)
      .tracked()
      .map(tale -> Tales.step(player, tale))
      .map(step -> goal(player, step))
      .orElse(GoalPayload.NONE);
    if (goal.equals(SENT.put(player, goal))) return;
    PacketDistributor.sendToPlayer(player, goal);
  }

  private static GoalPayload goal(ServerPlayer player, Step step) {
    if (step.at().isEmpty()) return GoalPayload.NONE;
    ResourceLocation place = step.at().get();
    GlobalPos spot = player.getData(SPOTS).get(place);
    if (spot != null && !isEmpty(player.server, spot)) {
      return new GoalPayload(Optional.of(spot), false);
    }
    // First the castle, then the places around it.
    Optional<GlobalPos> near = step
      .near()
      .map(other -> player.getData(SPOTS).get(other));
    boolean first =
      step.near().isPresent() &&
      near.isEmpty() &&
      !isNowhere(player, step.near().get());
    ResourceLocation next = first ? step.near().get() : place;
    if (isNowhere(player, next)) return GoalPayload.NONE;
    if (LOOKING.get(player.getUUID()) == null) look(player, next, near);
    return LOOKING.containsKey(player.getUUID())
      ? GoalPayload.SEARCHING
      : GoalPayload.NONE;
  }

  private static boolean isNowhere(
    ServerPlayer player,
    ResourceLocation place
  ) {
    return NOWHERE.getOrDefault(player, Set.of()).contains(place);
  }

  // A friend can be faster. There is another castle with another king.
  private static boolean isEmpty(MinecraftServer server, GlobalPos spot) {
    ServerLevel level = server.getLevel(spot.dimension());
    return level != null && EmptyThrones.isAt(level, spot.pos());
  }

  /** The next conversation may be in a closer town than the last one. */
  static void forget(ServerPlayer player, ResourceLocation place) {
    Map<ResourceLocation, GlobalPos> spots = new HashMap<>(
      player.getData(SPOTS)
    );
    if (spots.remove(place) != null) player.setData(SPOTS, Map.copyOf(spots));
  }

  // ---- looking for it ----

  private static void look(
    ServerPlayer player,
    ResourceLocation place,
    Optional<GlobalPos> near
  ) {
    MinecraftServer server = player.server;
    UUID who = player.getUUID();
    Search search = search(player, place, near);
    if (search == null) {
      giveUp(player, place);
      return;
    }
    LOOKING.put(who, place);
    search.from(0, TRIES).whenCompleteAsync((found, error) -> {
      LOOKING.remove(who);
      ServerPlayer now = server.getPlayerList().getPlayer(who);
      if (now == null) return;
      if (error != null || found.isEmpty()) {
        giveUp(now, place);
        return;
      }
      Map<ResourceLocation, GlobalPos> spots = new HashMap<>(
        now.getData(SPOTS)
      );
      spots.put(place, GlobalPos.of(search.level().dimension(), found.get()));
      now.setData(SPOTS, Map.copyOf(spots));
      follow(now);
    }, server);
  }

  private static void giveUp(ServerPlayer player, ResourceLocation place) {
    NOWHERE.computeIfAbsent(player, who -> new HashSet<>()).add(place);
  }

  private static Search search(
    ServerPlayer player,
    ResourceLocation place,
    Optional<GlobalPos> near
  ) {
    MinecraftServer server = player.server;
    if (!server.getWorldData().worldGenOptions().generateStructures()) {
      return null;
    }
    Holder<Structure> structure = server
      .registryAccess()
      .registryOrThrow(Registries.STRUCTURE)
      .getHolder(place)
      .orElse(null);
    if (structure == null) return null;
    for (ServerLevel level : server.getAllLevels()) {
      for (var placement : level
        .getChunkSource()
        .getGeneratorState()
        .getPlacementsForStructure(structure)) {
        if (!(placement instanceof RandomSpreadStructurePlacement spread)) {
          continue;
        }
        BlockPos start = near
          .filter(spot -> spot.dimension() == level.dimension())
          .map(GlobalPos::pos)
          .orElseGet(() -> start(player, level));
        return new Search(level, structure, spread, new ChunkPos(start));
      }
    }
    return null;
  }

  /** Where the hero would come out in another dimension. */
  private static BlockPos start(ServerPlayer player, ServerLevel level) {
    if (level == player.level()) return player.blockPosition();
    if (level.dimension() == Level.END) return BlockPos.ZERO;
    double scale = DimensionType.getTeleportationScale(
      player.level().dimensionType(),
      level.dimensionType()
    );
    return BlockPos.containing(player.getX() * scale, 0, player.getZ() * scale);
  }

  private record Search(
    ServerLevel level,
    Holder<Structure> structure,
    RandomSpreadStructurePlacement placement,
    ChunkPos start
  ) {
    CompletableFuture<Optional<BlockPos>> from(int first, int tries) {
      return CompletableFuture.supplyAsync(
        () -> scan(first),
        Util.backgroundExecutor()
      ).thenComposeAsync(cell -> {
        if (cell < 0 || tries == 0) {
          return CompletableFuture.completedFuture(Optional.empty());
        }
        ChunkPos chunk = chunk(cell);
        ServerChunkCache chunks = level.getChunkSource();
        return chunks
          .getChunkFuture(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS, true)
          .thenApplyAsync(this::middle, level.getServer())
          .thenComposeAsync(
            found ->
              found.isPresent()
                ? CompletableFuture.completedFuture(found)
                : from(cell + 1, tries - 1),
            Util.backgroundExecutor()
          );
      }, Util.backgroundExecutor());
    }

    private ChunkPos chunk(int cell) {
      return placement.getPotentialStructureChunk(
        level.getSeed(),
        start.x + CELLS.get(cell).x * placement.spacing(),
        start.z + CELLS.get(cell).z * placement.spacing()
      );
    }

    /** The first cell with the right land and enough room, or -1. */
    private int scan(int first) {
      ServerChunkCache chunks = level.getChunkSource();
      for (int cell = first; cell < CELLS.size(); cell++) {
        ChunkPos chunk = chunk(cell);
        if (
          placement.isStructureChunk(
            chunks.getGeneratorState(),
            chunk.x,
            chunk.z
          ) &&
          structure
            .value()
            .findValidGenerationPoint(
              new Structure.GenerationContext(
                level.registryAccess(),
                chunks.getGenerator(),
                chunks.getGenerator().getBiomeSource(),
                chunks.randomState(),
                level.getStructureManager(),
                level.getSeed(),
                chunk,
                level,
                structure.value().biomes()::contains
              )
            )
            .isPresent()
        ) return cell;
      }
      return -1;
    }

    // Old chunks can be from before this place existed, so better ask.
    private Optional<BlockPos> middle(ChunkResult<ChunkAccess> result) {
      ChunkAccess chunk = result.orElse(null);
      if (chunk == null) return Optional.empty();
      StructureStart found = chunk.getStartForStructure(structure.value());
      if (found == null || !found.isValid()) return Optional.empty();
      BlockPos middle = found.getBoundingBox().getCenter();
      return EmptyThrones.isAt(level, middle)
        ? Optional.empty()
        : Optional.of(middle);
    }
  }

  private Guide() {}
}
