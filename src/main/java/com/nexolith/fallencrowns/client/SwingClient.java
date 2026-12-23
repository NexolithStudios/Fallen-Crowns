package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.MeleeWeapon;
import com.nexolith.fallencrowns.combat.Move;
import com.nexolith.fallencrowns.combat.Swing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class SwingClient {

  private static final int HOLD_TO_CHARGE = 8;
  private static final int COMBO_BREAK = 10;
  private static final float MOVE_SPEED = 0.4F;
  private static final double DASH_SPEED = 0.95;

  private static boolean queued;
  private static boolean attackWasDown;
  private static int held;
  private static int combo;
  private static int comboTicks;

  // The normal attack never happens while a weapon with moves is in hand.
  @SubscribeEvent
  static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
    LocalPlayer player = Minecraft.getInstance().player;
    if (
      !event.isAttack() ||
      !(player.getMainHandItem().getItem() instanceof MeleeWeapon)
    ) return;

    event.setCanceled(true);
    event.setSwingHand(false);
    if (held == 0) queued = true;
  }

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    Player player = event.getEntity();
    if (!player.level().isClientSide) return;

    // The swing has to face where you look, not where the body was turned.
    if (Swing.active(player) != Move.NONE) player.setYBodyRot(player.getYRot());
    if (player instanceof LocalPlayer local) control(local);
  }

  private static void control(LocalPlayer player) {
    boolean attackDown = Minecraft.getInstance().options.keyAttack.isDown();
    boolean clicked = attackDown && !attackWasDown;
    attackWasDown = attackDown;

    // Minecraft ignores clicks while an item is in use, so ask the key itself.
    if (clicked && player.isBlocking()) {
      request(player, Move.SHIELD_BASH);
      return;
    }
    if (!(player.getMainHandItem().getItem() instanceof MeleeWeapon weapon)) {
      queued = false;
      held = 0;
      combo = 0;
      return;
    }

    held = attackDown && !player.isUsingItem() ? held + 1 : 0;
    if (comboTicks > 0 && --comboTicks == 0) combo = 0;

    Move active = Swing.active(player);
    if (active.isCharge()) {
      if (Swing.age(player) == active.next) {
        player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.4F);
      }
      if (held == 0 && !request(player, weapon.charged())) {
        request(player, Move.NONE);
      }
    } else if (queued) {
      if (combo >= weapon.combo().size()) combo = 0; // another weapon
      Move move = weapon.combo().get(combo);
      if (!request(player, move)) return; // still busy, try again next tick
      queued = false;
      combo = (combo + 1) % weapon.combo().size();
      comboTicks = move.length + COMBO_BREAK;
    } else if (held > HOLD_TO_CHARGE && active == Move.NONE) {
      request(player, weapon.charge());
    }
  }

  private static boolean request(LocalPlayer player, Move move) {
    if (!Swing.start(player, move)) return false;
    animate(player, move);
    PacketDistributor.sendToServer(new Swing.Payload(player.getId(), move));
    return true;
  }

  /** Another player started a move. */
  public static void show(Swing.Payload payload) {
    if (
      Minecraft.getInstance().level.getEntity(payload.playerId()) instanceof
        AbstractClientPlayer player
    ) {
      Swing.begin(player, payload.move());
      animate(player, payload.move());
    }
  }

  // The charge is a stance, so PlayerAnimations picks it up by itself.
  private static void animate(AbstractClientPlayer player, Move move) {
    if (move == Move.NONE || move.isCharge()) return;
    PlayerAnimations.play(player, move.animation, move.length, true);
  }

  @SubscribeEvent
  static void onMovementInput(MovementInputUpdateEvent event) {
    Player player = event.getEntity();
    Move move = Swing.active(player);
    if (move == Move.NONE) return;
    event.getInput().forwardImpulse *= MOVE_SPEED;
    event.getInput().leftImpulse *= MOVE_SPEED;

    if (move.dashesAt(Swing.age(player))) {
      Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
      player.setDeltaMovement(
        look.x * DASH_SPEED,
        player.getDeltaMovement().y,
        look.z * DASH_SPEED
      );
    }
  }

  private SwingClient() {}
}
