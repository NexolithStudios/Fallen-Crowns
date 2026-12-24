package com.nexolith.fallencrowns.story;

import com.mojang.serialization.Codec;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.MobKinds;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.mount.ModMounts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** What a hero knows about every creature, and that comes from winning. */
public final class Bestiary {

  /** More damage to creatures you know by heart. */
  public static final float MASTERY = 0.05F;

  public enum Knowledge {
    UNKNOWN(0),
    MET(1),
    STUDIED(5),
    MASTERED(15);

    /** How often you have to win for it. */
    public final int wins;

    Knowledge(int wins) {
      this.wins = wins;
    }
  }

  private static final Codec<Map<ResourceLocation, Integer>> CODEC =
    Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT);

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Map<ResourceLocation, Integer>>
  > WINS = Tales.ATTACHMENTS.register("bestiary", () ->
    AttachmentType.<Map<ResourceLocation, Integer>>builder(() -> Map.of())
      .serialize(CODEC)
      .copyOnDeath()
      .sync(
        (holder, viewer) -> holder == viewer,
        ByteBufCodecs.fromCodec(CODEC)
      )
      .build()
  );

  static void init() {}

  public static int wins(Player player, EntityType<?> type) {
    return player.getData(WINS).getOrDefault(EntityType.getKey(type), 0);
  }

  static void win(ServerPlayer player, EntityType<?> type) {
    Map<ResourceLocation, Integer> wins = new HashMap<>(player.getData(WINS));
    wins.merge(EntityType.getKey(type), 1, Integer::sum);
    player.setData(WINS, Map.copyOf(wins));
  }

  public static Knowledge about(Player player, EntityType<?> type) {
    int wins = wins(player, type);
    if (wins > 0 && isRare(type)) return Knowledge.MASTERED;
    Knowledge best = Knowledge.UNKNOWN;
    for (Knowledge knowledge : Knowledge.values()) {
      if (wins >= knowledge.wins) best = knowledge;
    }
    return best;
  }

  /** Nobody fights fifteen of them, so once has to be enough. */
  private static boolean isRare(EntityType<?> type) {
    MobKind kind = kind(type);
    return kind == null || kind.rank != MobKind.Rank.MOB;
  }

  /** Null for everything that can be ridden. */
  public static MobKind kind(EntityType<?> type) {
    return MobKinds.get(EntityType.getKey(type).getPath());
  }

  public static float bonus(Player player, EntityType<?> type) {
    return wins(player, type) > 0 && about(player, type) == Knowledge.MASTERED
      ? MASTERY
      : 0;
  }

  /** Everybody who lives in a castle of this realm. */
  public static List<EntityType<?>> of(Realm realm) {
    List<EntityType<?>> all = new ArrayList<>();
    for (MobKind kind : MobKinds.all()) {
      if (kind.realm == realm && !isElsewhere(kind)) {
        all.add(ModEntities.mob(kind.id));
      }
    }
    return all;
  }

  /** The roads, the wilds, and somebody at the very end. */
  public static List<EntityType<?>> others() {
    List<EntityType<?>> all = new ArrayList<>();
    for (MobKind kind : MobKinds.all()) {
      if (kind.id.startsWith("bandit")) all.add(ModEntities.mob(kind.id));
    }
    ModMounts.BEASTS.values().forEach(type -> all.add(type.get()));
    all.add(ModMounts.DRAGON.get());
    all.add(ModEntities.mob("first_king"));
    return all;
  }

  private static boolean isElsewhere(MobKind kind) {
    return kind.id.startsWith("bandit") || kind.id.equals("first_king");
  }

  /** How many creatures have a page in the journal. */
  public static int known(Player player) {
    return player.getData(WINS).size();
  }

  private Bestiary() {}
}
