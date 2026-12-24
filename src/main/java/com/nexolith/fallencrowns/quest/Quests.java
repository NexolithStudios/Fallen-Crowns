package com.nexolith.fallencrowns.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.FirstKing;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.net.QuestsPayload;
import com.nexolith.fallencrowns.net.ToastPayload;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.Quest.Kind;
import com.nexolith.fallencrowns.skill.HeroXp;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Keeps track of every player's quests. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Quests {

  private static final int MAX_ACTIVE = 6;
  private static final double SHARE_RANGE = 48;

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Log>
  > LOG = ATTACHMENTS.register("quests", () ->
    AttachmentType.builder(() -> new Log(List.of(), List.of(), List.of()))
      .serialize(Log.CODEC)
      .copyOnDeath()
      .build()
  );

  private static final class Log {

    static final Codec<Log> CODEC = RecordCodecBuilder.create(instance ->
      instance
        .group(
          Codec.INT.listOf()
            .fieldOf("active")
            .forGetter(log -> log.active),
          Codec.INT.listOf()
            .fieldOf("progress")
            .forGetter(log -> log.progress),
          Codec.INT.listOf()
            .fieldOf("done")
            .forGetter(log -> log.done)
        )
        .apply(instance, Log::new)
    );

    final List<Integer> active;
    final List<Integer> progress;
    final List<Integer> done;

    Log(List<Integer> active, List<Integer> progress, List<Integer> done) {
      this.active = new ArrayList<>(active);
      this.progress = new ArrayList<>(progress);
      this.done = new ArrayList<>(done);
    }
  }

  private static Log log(Player player) {
    return player.getData(LOG);
  }

  static boolean isActive(ServerPlayer player, Quest quest) {
    return log(player).active.contains(quest.index());
  }

  static boolean isReady(ServerPlayer player, Quest quest) {
    if (quest.kind().isDelivery()) {
      return (
        player.getInventory().countItem(quest.wanted()) >= quest.kind().goal
      );
    }
    Log log = log(player);
    int place = log.active.indexOf(quest.index());
    return place >= 0 && log.progress.get(place) >= quest.kind().goal;
  }

  /** The next quest somebody has for this player, or null. */
  @Nullable
  static Quest next(ServerPlayer player, String giver) {
    Log log = log(player);
    int reach = reach(player);
    for (Realm realm : Realm.values()) {
      for (Kind kind : Kind.values()) {
        Quest quest = new Quest(kind, realm);
        if (!kind.giver.equals(giver) || log.done.contains(quest.index())) {
          continue;
        }
        boolean open =
          kind != Kind.CHAMPION && kind != Kind.CROWN && realm.tier() <= reach;
        if (open || log.active.contains(quest.index())) return quest;
      }
    }
    return null;
  }

  /** One realm further than the hardest crown so far. */
  private static int reach(ServerPlayer player) {
    int reach = 1;
    for (Realm realm : Realm.values()) {
      if (Powers.of(player).has(Power.of(realm))) reach = realm.tier() + 1;
    }
    return Math.min(reach, Realm.values().length);
  }

  static boolean accept(ServerPlayer player, Quest quest) {
    Log log = log(player);
    if (log.active.contains(quest.index())) return false;
    if (log.active.size() >= MAX_ACTIVE) {
      player.displayClientMessage(
        Component.translatable("message.fallencrowns.quests_full"),
        true
      );
      return false;
    }
    log.active.add(quest.index());
    log.progress.add(0);
    update(player, quest);
    return true;
  }

  static boolean finish(ServerPlayer player, Quest quest) {
    if (!isActive(player, quest) || !isReady(player, quest)) return false;
    if (quest.kind().isDelivery()) take(player, quest);

    Log log = log(player);
    int place = log.active.indexOf(quest.index());
    log.active.remove(place);
    log.progress.remove(place);
    // Hunts can be done again and again.
    if (quest.kind() != Kind.HUNT || !log.done.contains(quest.index())) {
      log.done.add(quest.index());
    }
    for (ItemStack reward : quest.rewards()) {
      if (!player.getInventory().add(reward)) player.drop(reward, false);
    }
    player.giveExperiencePoints(40 + quest.realm().tier() * 20);
    Heroes.addXp(player, HeroXp.quest(quest.realm()));
    player.playNotifySound(ModSounds.QUEST.get(), SoundSource.PLAYERS, 1, 1);
    update(player, quest);
    return true;
  }

  private static void take(ServerPlayer player, Quest quest) {
    player
      .getInventory()
      .clearOrCountMatchingItems(
        stack -> stack.is(quest.wanted()),
        quest.kind().goal,
        player.inventoryMenu.getCraftSlots()
      );
  }

  /** Quest boards and scrolls: hand in a finished hunt, or get a new one. */
  public static boolean offerHunt(ServerPlayer player) {
    for (int index : List.copyOf(log(player).active)) {
      Quest quest = Quest.byIndex(index);
      if (quest.kind() == Kind.HUNT && finish(player, quest)) {
        player.displayClientMessage(
          Component.translatable(
            "message.fallencrowns.quest_done",
            quest.title()
          ),
          false
        );
        return true;
      }
    }
    Realm realm = Realm.byIndex(player.getRandom().nextInt(reach(player)));
    Quest hunt = new Quest(Kind.HUNT, realm);
    if (!accept(player, hunt)) return false;
    player.displayClientMessage(hunt.description(), false);
    return true;
  }

  // Everyone who helped nearby gets the kill.
  @SubscribeEvent
  static void onDeath(LivingDeathEvent event) {
    if (
      !(event.getEntity() instanceof RealmMob mob) ||
      mob instanceof FirstKing ||
      mob.level().isClientSide
    ) return;
    MobKind kind = mob.kind();
    Kind counts = switch (kind.rank) {
      case MOB -> Kind.HUNT;
      case MINI_BOSS -> Kind.CHAMPION;
      case BOSS -> Kind.CROWN;
    };
    for (Player near : mob.level().players()) {
      if (
        !(near instanceof ServerPlayer player) ||
        player.distanceTo(mob) > SHARE_RANGE
      ) continue;
      count(player, new Quest(counts, kind.realm));
      if (kind.isBoss()) {
        PacketDistributor.sendToPlayer(
          player,
          new ToastPayload("realm_cleared", kind.realm.id)
        );
      }
    }
  }

  private static void count(ServerPlayer player, Quest quest) {
    Log log = log(player);
    int place = log.active.indexOf(quest.index());
    if (place < 0) return;
    int progress = log.progress.get(place);
    if (progress >= quest.kind().goal) return;
    log.progress.set(place, progress + 1);
    if (progress + 1 == quest.kind().goal) update(player, quest);
    else sync(player);
  }

  private static void update(ServerPlayer player, Quest quest) {
    PacketDistributor.sendToPlayer(
      player,
      new ToastPayload("quest_updated", String.valueOf(quest.index()))
    );
    sync(player);
  }

  private static void sync(ServerPlayer player) {
    Log log = log(player);
    PacketDistributor.sendToPlayer(
      player,
      new QuestsPayload(List.copyOf(log.active), List.copyOf(log.progress))
    );
  }

  @SubscribeEvent
  static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) sync(player);
  }

  private Quests() {}
}
