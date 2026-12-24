package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.client.music.MusicDirector;
import com.nexolith.fallencrowns.client.screen.DialogueScreen;
import com.nexolith.fallencrowns.client.screen.StableScreen;
import com.nexolith.fallencrowns.client.screen.StorybookScreen;
import com.nexolith.fallencrowns.client.screen.WaystoneScreen;
import com.nexolith.fallencrowns.net.AgePayload;
import com.nexolith.fallencrowns.net.AnimatePayload;
import com.nexolith.fallencrowns.net.CutscenePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import com.nexolith.fallencrowns.net.EruptionPayload;
import com.nexolith.fallencrowns.net.GoalPayload;
import com.nexolith.fallencrowns.net.PlacePayload;
import com.nexolith.fallencrowns.net.QuestsPayload;
import com.nexolith.fallencrowns.net.StablePayload;
import com.nexolith.fallencrowns.net.StorybookPayload;
import com.nexolith.fallencrowns.net.SurroundingsPayload;
import com.nexolith.fallencrowns.net.TalePayload;
import com.nexolith.fallencrowns.net.ToastPayload;
import com.nexolith.fallencrowns.net.WaystonesPayload;
import com.nexolith.fallencrowns.quest.Townsfolk;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Tale;
import com.nexolith.fallencrowns.story.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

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
    QuestLog.update(payload.quests(), payload.progress());
  }

  public static void dialogue(DialoguePayload payload) {
    Minecraft mc = Minecraft.getInstance();
    if (
      !(mc.level.getEntity(payload.entityId()) instanceof Townsfolk folk)
    ) return;
    boolean over = payload.lines().isEmpty();
    if (mc.screen instanceof DialogueScreen talk && talk.isWith(folk)) {
      if (over) talk.onClose();
      else talk.update(payload);
    } else if (!over) mc.setScreen(new DialogueScreen(folk, payload));
  }

  public static void goal(GoalPayload payload) {
    TrackerHud.update(payload);
  }

  public static void storybook(StorybookPayload payload) {
    Minecraft.getInstance().setScreen(new StorybookScreen(payload.book()));
  }

  /** Chapters get big words, everything else a note in the corner. */
  public static void tale(TalePayload payload) {
    Minecraft mc = Minecraft.getInstance();
    ResourceLocation id = payload.tale();
    if (payload.news() == TalePayload.PAGE) {
      play(ModSounds.TORN_PAGE.get());
      toast(
        "page_found",
        Component.translatable("page.fallencrowns." + id.getPath())
      );
      return;
    }
    Tale tale = Tales.all(mc.level).get(id);
    if (tale == null) return;
    if (payload.news() == TalePayload.BEGUN && tale.isStory()) {
      HeroHud.chapter(id, tale);
      return;
    }
    if (payload.news() == TalePayload.DONE) play(ModSounds.QUEST.get());
    else if (payload.news() == TalePayload.BEGUN) play(ModSounds.TOAST.get());
    toast(
      switch (payload.news()) {
        case TalePayload.BEGUN -> "tale_begun";
        case TalePayload.DONE -> tale.isStory() ? "chapter_done" : "tale_done";
        default -> "journal";
      },
      Tale.title(id)
    );
  }

  private static void play(SoundEvent sound) {
    Minecraft.getInstance()
      .getSoundManager()
      .play(SimpleSoundInstance.forUI(sound, 1, 1));
  }

  private static void toast(String title, Component text) {
    Minecraft.getInstance()
      .getToasts()
      .addToast(
        new RealmToast(
          "quest_updated",
          Component.translatable("toast.fallencrowns." + title),
          text
        )
      );
  }

  public static void waystones(WaystonesPayload payload) {
    Minecraft.getInstance().setScreen(new WaystoneScreen(payload.here()));
  }

  public static void stable(StablePayload payload) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.screen instanceof StableScreen open) open.update(payload);
    else mc.setScreen(new StableScreen(payload));
  }

  public static void surroundings(SurroundingsPayload payload) {
    MusicDirector.enter(payload.surroundings());
  }

  public static void place(PlacePayload payload) {
    HeroHud.discover(payload);
  }

  public static void eruption(EruptionPayload payload) {
    EruptionClient.add(payload.eruption());
  }

  public static void age(AgePayload payload) {
    HeroHud.newAge(payload.age());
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
