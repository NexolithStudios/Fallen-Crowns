package com.nexolith.fallencrowns.quest;

import com.nexolith.fallencrowns.net.DialogueChoicePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Talking to townsfolk. The server decides what they have to say. */
public final class Dialogue {

  public static final int CHAT = 0;
  public static final int OFFER = 1;
  public static final int WAITING = 2;
  public static final int READY = 3;
  public static final int THANKS = 4;

  public static final int TRADE = 0;
  public static final int ACCEPT = 1;
  public static final int HAND_IN = 2;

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
        state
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
      default -> {
      }
    }
  }

  private Dialogue() {}
}
