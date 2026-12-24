package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.net.DialoguePayload.Topic;
import com.nexolith.fallencrowns.quest.Townsfolk;
import com.nexolith.fallencrowns.story.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** What hovers above somebody's head: a story, news, or a reward. */
public final class Marks {

  private static final String WAITING = "waiting";

  @Nullable
  public static String of(Townsfolk folk) {
    Player player = Minecraft.getInstance().player;
    if (player == null) return null;
    String person = folk.person();
    boolean waits = false;
    for (ResourceLocation tale : Tales.waitingFor(player, person)) {
      if (Tales.isReady(player, Tales.step(player, tale))) return Topic.STORY;
      waits = true;
    }
    if (QuestLog.isReadyFor(person)) return Topic.DONE;
    if (!Tales.offers(player, person).isEmpty()) return Topic.NEW;
    return waits ? WAITING : null;
  }

  private Marks() {}
}
