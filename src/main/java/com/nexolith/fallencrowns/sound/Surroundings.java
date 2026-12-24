package com.nexolith.fallencrowns.sound;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.net.SurroundingsPayload;
import com.nexolith.fallencrowns.raid.Raids;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What a hero stands in. Only the server knows, but the music needs it, too. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public enum Surroundings {
  WILD,
  TOWN,
  CASTLE,
  RAID;

  private static final Map<ServerPlayer, Surroundings> TOLD =
    new WeakHashMap<>();

  /** Tells the game of this hero, but only when something has changed. */
  public static void tell(
    ServerPlayer player,
    @Nullable ResourceLocation structure
  ) {
    Surroundings now = Raids.isAround(player) ? RAID : of(structure);
    if (TOLD.getOrDefault(player, WILD) == now) return;
    TOLD.put(player, now);
    PacketDistributor.sendToPlayer(player, new SurroundingsPayload(now));
  }

  // The game of a hero starts from zero after a death or in another world.
  @SubscribeEvent
  static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) TOLD.remove(player);
  }

  @SubscribeEvent
  static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) TOLD.remove(player);
  }

  /** Inns are a small piece of the town. */
  private static Surroundings of(@Nullable ResourceLocation structure) {
    if (structure == null) return WILD;
    String name = structure.getPath();
    if (name.equals("crownrest") || name.endsWith("inn")) return TOWN;
    for (Realm realm : Realm.values()) {
      if (name.equals(realm.castle)) return CASTLE;
    }
    return WILD;
  }
}
