package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Dodge;
import com.nexolith.fallencrowns.combat.Dodge.Direction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class DodgeClient {

  public static final KeyMapping KEY = new KeyMapping(
    "key.fallencrowns.dodge",
    GLFW.GLFW_KEY_LEFT_ALT,
    "key.categories.fallencrowns"
  );

  private static final double END_SPEED = 0.08;

  private static Direction direction = Direction.BACK;
  private static Vec3 path = Vec3.ZERO;
  private static int ticksLeft;
  private static boolean sprinting;

  // Fires right before the player moves, so the push lands in the same tick.
  @SubscribeEvent
  static void onMovementInput(MovementInputUpdateEvent event) {
    if (!(event.getEntity() instanceof LocalPlayer player)) return;

    Input input = event.getInput();
    boolean pressed = false;
    while (KEY.consumeClick()) pressed = true;
    if (pressed && ticksLeft == 0) start(player, input);

    if (ticksLeft == 0) {
      if (sprinting && input.up) player.setSprinting(true);
      sprinting = false;
      return;
    }

    double speed = Mth.lerp(
      (double) ticksLeft / direction.ticks,
      END_SPEED,
      direction.speed
    );
    player.setDeltaMovement(
      path.x * speed,
      player.getDeltaMovement().y,
      path.z * speed
    );
    input.forwardImpulse = 0;
    input.leftImpulse = 0;
    input.jumping = false;
    ticksLeft--;
  }

  private static void start(LocalPlayer player, Input input) {
    int forward = (input.up ? 1 : 0) - (input.down ? 1 : 0);
    int left = (input.left ? 1 : 0) - (input.right ? 1 : 0);
    if (forward == 0 && left == 0) forward = -1; // standing still: step back

    Direction wanted;
    if (forward != 0) wanted = forward > 0 ? Direction.FORWARD : Direction.BACK;
    else wanted = left > 0 ? Direction.LEFT : Direction.RIGHT;
    if (!Dodge.start(player, wanted)) return;

    direction = wanted;
    ticksLeft = wanted.ticks;
    sprinting = player.isSprinting();
    path = new Vec3(left, 0, forward)
      .normalize()
      .yRot(-player.getYRot() * Mth.DEG_TO_RAD);
    animate(player, wanted);
    PacketDistributor.sendToServer(new Dodge.Payload(player.getId(), wanted));
  }

  /** Another player dodged. */
  public static void show(Dodge.Payload payload) {
    if (
      Minecraft.getInstance().level.getEntity(payload.playerId()) instanceof
        AbstractClientPlayer player
    ) {
      Dodge.begin(player, payload.direction());
      animate(player, payload.direction());
    }
  }

  private static void animate(
    AbstractClientPlayer player,
    Direction direction
  ) {
    PlayerAnimations.play(player, direction.animation, direction.ticks, false);
    for (int i = 0; i < 6; i++) {
      player
        .level()
        .addParticle(
          ParticleTypes.POOF,
          player.getRandomX(0.6),
          player.getY() + 0.1,
          player.getRandomZ(0.6),
          0,
          0.02,
          0
        );
    }
  }

  // Without this the body turns sideways during a sidestep.
  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    Player player = event.getEntity();
    if (!player.level().isClientSide) return;
    Direction active = Dodge.active(player);
    if (active == Direction.LEFT || active == Direction.RIGHT) {
      player.setYBodyRot(player.getYRot());
    }
  }

  private DodgeClient() {}
}
