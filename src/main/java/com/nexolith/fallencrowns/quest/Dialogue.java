package com.nexolith.fallencrowns.quest;

import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.net.DialogueChoicePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import com.nexolith.fallencrowns.raid.Raids;
import com.nexolith.fallencrowns.raid.Town;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

/** Talking to townsfolk. The server decides what they have to say. */
public final class Dialogue {

  public static final int CHAT = 0;
  public static final int OFFER = 1;
  public static final int WAITING = 2;
  public static final int READY = 3;
  public static final int THANKS = 4;
  public static final int RAID = 5;
  public static final int RESTED = 6;
  public static final int POOR = 7;

  public static final int TRADE = 0;
  public static final int ACCEPT = 1;
  public static final int HAND_IN = 2;
  public static final int SPECIAL = 3;

  private static final int BED_PRICE = 3;
  private static final int RESTED_TICKS = 24000;
  private static final int MORNING = 1000;

  static void open(ServerPlayer player, Townsfolk folk) {
    Quest quest = Quests.next(player, folk.role());
    int state = CHAT;
    if (quest != null) {
      if (!Quests.isActive(player, quest)) state = OFFER;
      else state = Quests.isReady(player, quest) ? READY : WAITING;
    }
    send(player, folk, quest, state);
  }

  private static void send(
    ServerPlayer player,
    Townsfolk folk,
    Quest quest,
    int state
  ) {
    PacketDistributor.sendToPlayer(
      player,
      new DialoguePayload(
        folk.getId(),
        folk.role(),
        quest == null ? 0 : quest.index(),
        state,
        hasSpecial(player, folk)
      )
    );
  }

  public static void onChoice(
    ServerPlayer player,
    DialogueChoicePayload payload
  ) {
    if (
      !(player.level().getEntity(payload.entityId()) instanceof
        Townsfolk folk) ||
      folk.distanceTo(player) > 8
    ) return;
    Quest quest = Quests.next(player, folk.role());
    switch (payload.choice()) {
      case TRADE -> folk.trade(player);
      case ACCEPT -> {
        if (quest != null && Quests.accept(player, quest)) folk.nod();
      }
      case HAND_IN -> {
        if (quest != null && Quests.finish(player, quest)) {
          folk.nod();
          send(player, folk, quest, THANKS);
        }
      }
      case SPECIAL -> {
        if (!hasSpecial(player, folk)) return;
        folk.nod();
        if (folk.role().equals("innkeeper")) {
          send(player, folk, null, rest(player) ? RESTED : POOR);
        } else {
          Town town = Town.at(player.serverLevel(), folk.blockPosition());
          Raids.start(player.serverLevel(), town, player);
          send(player, folk, null, RAID);
        }
      }
      default -> {
      }
    }
  }

  /** Every inn has a bed. The captain calls the enemy if the town is ready. */
  private static boolean hasSpecial(ServerPlayer player, Townsfolk folk) {
    if (folk.role().equals("innkeeper")) return true;
    if (!folk.role().equals("captain")) return false;
    ServerLevel level = player.serverLevel();
    Town town = Town.at(level, folk.blockPosition());
    return town != null && Raids.canStart(level, town);
  }

  /** Healthy, well fed and full of ideas. You also wake up here from now on. */
  private static boolean rest(ServerPlayer player) {
    Item coin = ModItems.get("silver_coin");
    if (player.getInventory().countItem(coin) < BED_PRICE) return false;
    player
      .getInventory()
      .clearOrCountMatchingItems(
        stack -> stack.is(coin),
        BED_PRICE,
        player.inventoryMenu.getCraftSlots()
      );
    player.heal(player.getMaxHealth());
    player.getFoodData().eat(8, 0.6F);
    player.addEffect(new MobEffectInstance(ModEffects.RESTED, RESTED_TICKS));
    player.addEffect(
      new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false)
    );
    ServerLevel level = player.serverLevel();
    player.setRespawnPosition(
      level.dimension(),
      player.blockPosition(),
      player.getYRot(),
      true,
      true
    );
    // Whoever travels alone sleeps until the sun is up.
    if (level.isNight() && level.players().size() == 1) {
      long day = level.getDayTime() / 24000 + 1;
      level.setDayTime(day * 24000 + MORNING);
    }
    return true;
  }

  private Dialogue() {}
}
