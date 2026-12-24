package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.mount.Mount;
import com.nexolith.fallencrowns.mount.MountKind;
import com.nexolith.fallencrowns.net.RidingPayload;
import com.nexolith.fallencrowns.net.RidingPayload.Signal;
import com.nexolith.fallencrowns.net.StableActionPayload;
import com.nexolith.fallencrowns.net.StableActionPayload.Action;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** The rider's keys, and a camera that sees more than the dragon's neck. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class MountClient {

  public static final KeyMapping ATTACK = key("mount_attack", GLFW.GLFW_KEY_R);
  public static final KeyMapping WHISTLE = key("whistle", GLFW.GLFW_KEY_G);
  private static final KeyMapping STABLE = key("stable", GLFW.GLFW_KEY_U);

  private static boolean attackDown;
  private static boolean wasRiding;
  private static boolean pulledBack;
  private static float distance = 1;
  private static float distanceBefore = 1;
  private static int ridingFor;

  private static KeyMapping key(String name, int key) {
    return new KeyMapping(
      "key.fallencrowns." + name,
      key,
      "key.categories.fallencrowns"
    );
  }

  public static void registerKeys(RegisterKeyMappingsEvent event) {
    event.register(ATTACK);
    event.register(WHISTLE);
    event.register(STABLE);
  }

  /** The mount you steer right now, if any. */
  public static Mount ridden(LocalPlayer player) {
    return player != null &&
      player.getVehicle() instanceof Mount mount &&
      mount.getControllingPassenger() == player
      ? mount
      : null;
  }

  /** Ticks since you got on. */
  public static int ridingFor() {
    return ridingFor;
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) return;
    while (WHISTLE.consumeClick()) ask(Action.WHISTLE);
    while (STABLE.consumeClick()) ask(Action.OPEN);

    Mount mount = ridden(mc.player);
    ridingFor = mount == null ? 0 : ridingFor + 1;
    boolean down = mount != null && ATTACK.isDown() && mc.screen == null;
    if (down != attackDown) {
      attackDown = down;
      PacketDistributor.sendToServer(
        new RidingPayload(down ? Signal.ATTACK : Signal.STOP_ATTACK)
      );
    }
    tickCamera(mc, mount);
  }

  // The game itself forgets the sneak key right away while you ride.
  @SubscribeEvent
  static void onInput(MovementInputUpdateEvent event) {
    Mount mount = ridden((LocalPlayer) event.getEntity());
    if (mount != null) mount.sink(event.getInput().shiftKeyDown);
  }

  private static void ask(Action action) {
    PacketDistributor.sendToServer(new StableActionPayload(action));
  }

  // From its back you would only see its neck, so the camera steps behind it.
  // Whoever wants the other view just presses the camera key.
  private static void tickCamera(Minecraft mc, Mount mount) {
    boolean riding = mount != null && mount.kind() == MountKind.DRAGON;
    if (riding && !wasRiding && ClientSettings.MOUNT_CAMERA.get()) {
      pulledBack = mc.options.getCameraType().isFirstPerson();
      if (pulledBack) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    } else if (!riding && wasRiding && pulledBack) {
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      pulledBack = false;
    }
    wasRiding = riding;
    float room = riding ? 0.45F : 0.2F;
    if (mount != null && mount.isFlying()) room = 0.75F;
    float wanted = mount == null ? 1 : 1 + mount.getBbHeight() * room;
    distanceBefore = distance;
    distance = Mth.lerp(0.12F, distance, wanted);
  }

  private static float distance(float partialTick) {
    return Mth.lerp(partialTick, distanceBefore, distance);
  }

  /** The camera looks over its back, or you would never see its fire. */
  public static float cameraLift(float partialTick) {
    return (distance(partialTick) - 1) * 1.15F;
  }

  @SubscribeEvent
  static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
    float partialTick = event.getCamera().getPartialTickTime();
    event.setDistance(event.getDistance() * distance(partialTick));
  }

  private MountClient() {}
}
