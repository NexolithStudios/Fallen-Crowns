package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.client.ClientHandlers;
import com.nexolith.fallencrowns.combat.Dodge;
import com.nexolith.fallencrowns.combat.Stamina;
import com.nexolith.fallencrowns.combat.Swing;
import com.nexolith.fallencrowns.cutscene.Cutscenes;
import com.nexolith.fallencrowns.menu.HeroMenu;
import com.nexolith.fallencrowns.mount.Mount;
import com.nexolith.fallencrowns.mount.Stables;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.Dialogue;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.story.Tales;
import com.nexolith.fallencrowns.survival.Wells;
import com.nexolith.fallencrowns.travel.Waystones;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {

  public static void register(RegisterPayloadHandlersEvent event) {
    Dodge.registerPayload(event);
    Swing.registerPayload(event);

    PayloadRegistrar registrar = event.registrar("1");
    registrar.playToServer(
      PowerPayload.TYPE,
      PowerPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Powers.onRequest(player, payload);
        }
      }
    );
    registrar.playToServer(
      SkillPayload.TYPE,
      SkillPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Heroes.onRequest(player, payload);
        }
      }
    );
    registrar.playToServer(
      SipPayload.TYPE,
      SipPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) Wells.sip(player);
      }
    );
    registrar.playToServer(
      OpenHeroPayload.TYPE,
      OpenHeroPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          HeroMenu.open(player);
        }
      }
    );
    registrar.playToServer(
      DialogueChoicePayload.TYPE,
      DialogueChoicePayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Dialogue.onChoice(player, payload);
        }
      }
    );
    registrar.playToServer(
      TravelPayload.TYPE,
      TravelPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Waystones.onRequest(player, payload);
        }
      }
    );
    registrar.playToServer(
      RidingPayload.TYPE,
      RidingPayload.CODEC,
      (payload, context) -> {
        if (
          context.player().getVehicle() instanceof Mount mount &&
          mount.getControllingPassenger() == context.player()
        ) mount.onSignal(payload.signal());
      }
    );
    registrar.playToServer(
      StableActionPayload.TYPE,
      StableActionPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Stables.onRequest(player, payload);
        }
      }
    );
    registrar.playToServer(
      TrackPayload.TYPE,
      TrackPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Tales.track(player, payload.tale());
        }
      }
    );
    registrar.playToClient(
      TalePayload.TYPE,
      TalePayload.CODEC,
      (payload, context) -> ClientHandlers.tale(payload)
    );
    registrar.playToClient(
      GoalPayload.TYPE,
      GoalPayload.CODEC,
      (payload, context) -> ClientHandlers.goal(payload)
    );
    registrar.playToClient(
      StorybookPayload.TYPE,
      StorybookPayload.CODEC,
      (payload, context) -> ClientHandlers.storybook(payload)
    );
    registrar.playToClient(
      StablePayload.TYPE,
      StablePayload.CODEC,
      (payload, context) -> ClientHandlers.stable(payload)
    );
    registrar.playToClient(
      WaystonesPayload.TYPE,
      WaystonesPayload.CODEC,
      (payload, context) -> ClientHandlers.waystones(payload)
    );
    registrar.playToClient(
      AnimatePayload.TYPE,
      AnimatePayload.CODEC,
      (payload, context) -> ClientHandlers.animate(payload)
    );
    registrar.playToClient(
      PowersPayload.TYPE,
      PowersPayload.CODEC,
      (payload, context) -> Powers.receive(context.player(), payload)
    );
    registrar.playToClient(
      StaminaPayload.TYPE,
      StaminaPayload.CODEC,
      (payload, context) -> Stamina.receive(context.player(), payload)
    );
    registrar.playToClient(
      PlacePayload.TYPE,
      PlacePayload.CODEC,
      (payload, context) -> ClientHandlers.place(payload)
    );
    registrar.playToClient(
      SurroundingsPayload.TYPE,
      SurroundingsPayload.CODEC,
      (payload, context) -> ClientHandlers.surroundings(payload)
    );
    registrar.playToClient(
      QuestsPayload.TYPE,
      QuestsPayload.CODEC,
      (payload, context) -> ClientHandlers.quests(payload)
    );
    registrar.playToClient(
      DialoguePayload.TYPE,
      DialoguePayload.CODEC,
      (payload, context) -> ClientHandlers.dialogue(payload)
    );
    registrar.playToClient(
      EruptionPayload.TYPE,
      EruptionPayload.CODEC,
      (payload, context) -> ClientHandlers.eruption(payload)
    );
    registrar.playToClient(
      AgePayload.TYPE,
      AgePayload.CODEC,
      (payload, context) -> ClientHandlers.age(payload)
    );
    registrar.playToClient(
      ToastPayload.TYPE,
      ToastPayload.CODEC,
      (payload, context) -> ClientHandlers.toast(payload)
    );
    registrar.playToClient(
      CutscenePayload.TYPE,
      CutscenePayload.CODEC,
      (payload, context) -> ClientHandlers.cutscene(payload)
    );
    registrar.playBidirectional(
      CutsceneEndPayload.TYPE,
      CutsceneEndPayload.CODEC,
      (payload, context) -> {
        if (context.player() instanceof ServerPlayer player) {
          Cutscenes.skip(player);
        } else {
          ClientHandlers.endCutscene();
        }
      }
    );
  }

  /** Plays a player animation for everyone who can see them. */
  public static void animate(
    ServerPlayer player,
    String animation,
    int ticks,
    boolean firstPerson
  ) {
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(
      player,
      new AnimatePayload(player.getId(), animation, ticks, firstPerson)
    );
  }

  private ModNetwork() {}
}
