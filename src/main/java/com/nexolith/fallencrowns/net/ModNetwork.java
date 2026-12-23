package com.nexolith.fallencrowns.net;

import com.nexolith.fallencrowns.client.ClientHandlers;
import com.nexolith.fallencrowns.combat.Dodge;
import com.nexolith.fallencrowns.combat.Stamina;
import com.nexolith.fallencrowns.combat.Swing;
import com.nexolith.fallencrowns.cutscene.Cutscenes;
import com.nexolith.fallencrowns.menu.HeroMenu;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.Dialogue;
import com.nexolith.fallencrowns.skill.Heroes;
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
