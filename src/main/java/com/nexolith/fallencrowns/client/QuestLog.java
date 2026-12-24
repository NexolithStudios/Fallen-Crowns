package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.quest.Quest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** What the server told us about the everyday quests. */
public final class QuestLog {

  private static List<Integer> quests = List.of();
  private static List<Integer> progress = List.of();

  static void update(List<Integer> active, List<Integer> counts) {
    quests = active;
    progress = counts;
  }

  public static List<Quest> all() {
    List<Quest> all = new ArrayList<>();
    for (int index : quests) all.add(Quest.byIndex(index));
    return all;
  }

  public static int count(Quest quest) {
    int goal = quest.kind().goal;
    if (quest.isDelivery()) {
      return Math.min(
        goal,
        Minecraft.getInstance().player.getInventory().countItem(quest.wanted())
      );
    }
    int place = quests.indexOf(quest.index());
    return place < 0 ? 0 : progress.get(place);
  }

  public static boolean isReady(Quest quest) {
    return count(quest) >= quest.kind().goal;
  }

  /** Whether somebody waits for a quest that is done. */
  static boolean isReadyFor(String person) {
    return all()
      .stream()
      .anyMatch(quest -> quest.kind().giver.equals(person) && isReady(quest));
  }

  private QuestLog() {}
}
