package com.nexolith.fallencrowns.client.cutscene;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.ClientSettings;
import com.nexolith.fallencrowns.client.music.MusicDirector;
import com.nexolith.fallencrowns.cutscene.Film.Shot;
import com.nexolith.fallencrowns.cutscene.Film.View;
import com.nexolith.fallencrowns.cutscene.Film.Walk;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.net.CutsceneEndPayload;
import com.nexolith.fallencrowns.net.CutscenePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Moves the camera through a film and keeps the player's hands off. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class CutsceneClient {

  /** What the camera shows in one frame. */
  public record Frame(
    Vec3 pos,
    float yaw,
    float pitch,
    float roll,
    float fov,
    boolean showsPlayer
  ) {}

  static final int SKIP_TICKS = 14;
  private static final int WALL_STEPS = 20;

  @Nullable
  static CutscenePayload show;

  static int age;
  static int skipping;
  private static double walkedFrom;

  /** They wait here until the film is over. */
  private static final List<Toast> TOASTS = new ArrayList<>();

  private static long lastToast;

  public static void start(CutscenePayload payload) {
    Minecraft mc = Minecraft.getInstance();
    show = payload;
    age = 0;
    skipping = 0;
    walkedFrom = Double.NaN;
    CutsceneCues.reset();
    MusicDirector.startFilm(payload);
    // The ones from a moment ago belong to the same event.
    if (Util.getMillis() - lastToast > 1500) TOASTS.clear();
    else mc.getToasts().clear();
    mc.setScreen(null);
    mc.gameRenderer.setRenderHand(false);
    RealmMob boss = boss();
    if (boss != null) boss.noCulling = true;
    if (!ClientSettings.CUTSCENES.get()) skip();
  }

  public static void stop() {
    if (show == null) return;
    Minecraft mc = Minecraft.getInstance();
    show = null;
    CutsceneCues.reset();
    MusicDirector.endFilm();
    mc.gameRenderer.setRenderHand(true);
    List<Toast> toasts = List.copyOf(TOASTS);
    TOASTS.clear();
    toasts.forEach(mc.getToasts()::addToast);
  }

  public static boolean isPlaying() {
    return show != null;
  }

  private static void skip() {
    PacketDistributor.sendToServer(new CutsceneEndPayload());
  }

  /** Bosses get some extra light in their own film. */
  public static boolean isStar(Entity entity) {
    return show != null && show.bossId() == entity.getId();
  }

  @Nullable
  static RealmMob boss() {
    return show != null &&
      Minecraft.getInstance().level != null &&
      Minecraft.getInstance().level.getEntity(show.bossId()) instanceof
        RealmMob boss
      ? boss
      : null;
  }

  /** Seconds since the film started. */
  static double time(float partialTick) {
    return (age + partialTick) / 20.0;
  }

  // ---- camera ----

  /** Null while there is no film. Asked for every frame. */
  @Nullable
  public static Frame frame(float partialTick) {
    LocalPlayer player = Minecraft.getInstance().player;
    if (show == null || player == null) return null;
    double time = time(partialTick);
    List<Shot> shots = show.film().shots();
    Shot shot = shots.getFirst();
    for (Shot next : shots) if (next.from() <= time) shot = next;

    double done = Mth.clamp(
      (time - shot.from()) / Math.max(0.01, shot.to() - shot.from()),
      0,
      1
    );
    double smooth = Mth.smoothstep(done);
    View view = between(shot.views(), shot.soft() ? smooth : done);
    Vec3 look = show.stage().at(view.look());
    Vec3 eye = outOfWalls(show.stage().at(view.eye()), look);
    Vec3 way = look.subtract(eye);
    float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    float pitch = (float) (-Mth.atan2(way.y, way.horizontalDistance()) *
      Mth.RAD_TO_DEG);
    float fov = (float) view.fov();
    Vec3 shake = CutsceneCues.shake(time);
    if (shot.home()) {
      float home = (float) smooth;
      eye = eye.lerp(player.getEyePosition(partialTick), home);
      yaw = Mth.rotLerp(home, yaw, player.getViewYRot(partialTick));
      pitch = Mth.lerp(home, pitch, player.getViewXRot(partialTick));
      fov = Mth.lerp(home, fov, Minecraft.getInstance().options.fov().get());
      shake = shake.scale(1 - home);
    }
    // On its way into the player's eyes it would see the head from inside.
    boolean outside = eye.distanceTo(player.getEyePosition(partialTick)) > 1.4;
    return new Frame(
      eye,
      yaw + (float) shake.x,
      pitch + (float) shake.y,
      (float) (view.roll() + shake.z),
      fov,
      outside
    );
  }

  /** A smooth line through all views. */
  private static View between(List<View> views, double done) {
    if (views.size() == 1) return views.getFirst();
    double place = done * (views.size() - 1);
    int i = Math.min((int) place, views.size() - 2);
    float part = (float) (place - i);
    View a = views.get(Math.max(0, i - 1));
    View b = views.get(i);
    View c = views.get(i + 1);
    View d = views.get(Math.min(views.size() - 1, i + 2));
    return new View(
      curve(part, a.eye(), b.eye(), c.eye(), d.eye()),
      curve(part, a.look(), b.look(), c.look(), d.look()),
      Mth.lerp(part, b.fov(), c.fov()),
      Mth.lerp(part, b.roll(), c.roll())
    );
  }

  private static Vec3 curve(float part, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
    return new Vec3(
      Mth.catmullrom(part, (float) a.x, (float) b.x, (float) c.x, (float) d.x),
      Mth.catmullrom(part, (float) a.y, (float) b.y, (float) c.y, (float) d.y),
      Mth.catmullrom(part, (float) a.z, (float) b.z, (float) c.z, (float) d.z)
    );
  }

  // Somebody may have built something where the camera wants to be.
  private static Vec3 outOfWalls(Vec3 eye, Vec3 look) {
    var level = Minecraft.getInstance().level;
    for (int i = 0; i < WALL_STEPS; i++) {
      Vec3 pos = eye.lerp(look, i / (double) WALL_STEPS);
      BlockPos block = BlockPos.containing(pos);
      if (!level.getBlockState(block).isViewBlocking(level, block)) return pos;
    }
    return eye;
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  static void onFov(ViewportEvent.ComputeFov event) {
    if (!event.usedConfiguredFov()) return;
    Frame frame = frame((float) event.getPartialTick());
    if (frame != null) event.setFOV(frame.fov);
  }

  // ---- the player ----

  @SubscribeEvent
  static void beforeTick(ClientTickEvent.Pre event) {
    if (show == null) return;
    for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
      while (key.consumeClick()) {}
    }
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (show == null || mc.isPaused()) return;
    if (mc.level == null || mc.player == null) {
      stop();
      return;
    }
    age++;
    CutsceneCues.tick(mc.level, age);
    if (mc.options.keyJump.isDown() && mc.screen == null) {
      if (++skipping == SKIP_TICKS) skip();
    } else if (skipping < SKIP_TICKS) skipping = 0;
    // The server says when it is over, this is only for lost connections.
    if (age > show.film().length() * 20 + 40) stop();
  }

  @SubscribeEvent
  static void onNameTag(RenderNameTagEvent event) {
    if (show != null) event.setCanRender(TriState.FALSE);
  }

  // They walk in by themselves and look at the boss.
  @SubscribeEvent(priority = EventPriority.LOWEST)
  static void onMove(MovementInputUpdateEvent event) {
    if (show == null || !(event.getEntity() instanceof LocalPlayer player)) {
      return;
    }
    Input input = event.getInput();
    input.up = input.down = input.left = input.right = false;
    input.jumping = input.shiftKeyDown = false;
    input.leftImpulse = 0;
    input.forwardImpulse = walkSpeed(player);
    player.setSprinting(false);
    if (input.forwardImpulse > 0) input.up = true;
    float yaw = show.stage().yaw() + 180;
    player.setYRot(yaw);
    player.yRotO = yaw;
    player.setXRot(0);
  }

  private static float walkSpeed(LocalPlayer player) {
    if (show.film().walk().isEmpty()) return 0;
    Walk walk = show.film().walk().get();
    double done = (time(0) - walk.from()) / (walk.to() - walk.from());
    if (done < 0 || done > 1) return 0;
    double distance = player
      .position()
      .subtract(show.stage().origin())
      .dot(show.stage().turn(new Vec3(0, 0, 1)));
    if (Double.isNaN(walkedFrom)) walkedFrom = distance;
    double wanted = walkedFrom + (walk.end() - walk.start()) * done;
    return (float) Mth.clamp((distance - wanted) * 1.7, 0, 1);
  }

  @SubscribeEvent
  static void onTurn(CalculatePlayerTurnEvent event) {
    // The only number that makes the game multiply the mouse with zero.
    if (show != null) event.setMouseSensitivity(-1 / 3.0);
  }

  @SubscribeEvent
  static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
    if (show == null) return;
    event.setSwingHand(false);
    event.setCanceled(true);
  }

  @SubscribeEvent
  static void onScreen(ScreenEvent.Opening event) {
    if (
      show != null &&
      !(event.getNewScreen() instanceof PauseScreen) &&
      !(event.getNewScreen() instanceof DeathScreen)
    ) event.setCanceled(true);
  }

  @SubscribeEvent
  static void onToast(ToastAddEvent event) {
    long now = Util.getMillis();
    if (show == null && now - lastToast > 1500) TOASTS.clear();
    lastToast = now;
    TOASTS.add(event.getToast());
    if (show != null) event.setCanceled(true);
  }

  @SubscribeEvent
  static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
    TOASTS.clear();
    stop();
  }

  private CutsceneClient() {}
}
