package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.client.screen.DialogueScreen;
import com.nexolith.fallencrowns.client.screen.QuestScreen;
import com.nexolith.fallencrowns.client.screen.WaystoneScreen;
import com.nexolith.fallencrowns.net.AnimatePayload;
import com.nexolith.fallencrowns.net.CutscenePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import com.nexolith.fallencrowns.net.PlacePayload;
import com.nexolith.fallencrowns.net.QuestsPayload;
import com.nexolith.fallencrowns.net.ToastPayload;
import com.nexolith.fallencrowns.net.WaystonesPayload;
import com.nexolith.fallencrowns.quest.Townsfolk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/** What the client does with the server's packets. */
public final class ClientHandlers {

  public static void animate(AnimatePayload payload) {
    if (
      Minecraft.getInstance().level.getEntity(payload.playerId()) instanceof
        AbstractClientPlayer player
    ) {
      PlayerAnimations.play(
        player,
        payload.animation(),
        payload.ticks(),
        payload.firstPerson()
      );
    }
  }

  public static void quests(QuestsPayload payload) {
    QuestScreen.update(payload.quests(), payload.progress());
  }

  public static void dialogue(DialoguePayload payload) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level.getEntity(payload.entityId()) instanceof Townsfolk folk) {
      mc.setScreen(new DialogueScreen(folk, payload));
    }
  }

  public static void waystones(WaystonesPayload payload) {
    Minecraft.getInstance().setScreen(new WaystoneScreen(payload.here()));
  }

  public static void place(PlacePayload payload) {
    HeroHud.discover(payload);
  }

  public static void toast(ToastPayload payload) {
    Minecraft.getInstance().getToasts().addToast(new RealmToast(payload));
  }

  public static void cutscene(CutscenePayload payload) {
    CutsceneClient.start(payload);
  }

  public static void endCutscene() {
    CutsceneClient.stop();
  }

  private ClientHandlers() {}
}
