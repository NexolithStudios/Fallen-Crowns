package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.Eruption;
import com.nexolith.fallencrowns.particle.ModParticles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draws the slices of the floor that are about to burn, and their fire. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class EruptionClient {

  private static final ResourceLocation FLOOR = FallenCrowns.id(
    "textures/effect/eruption_floor.png"
  );
  private static final ResourceLocation LIGHT = FallenCrowns.id(
    "textures/effect/eruption_light.png"
  );

  private static final int STEPS = 12;
  private static final float[] WALLS = { 0.24F, 0.44F, 0.64F, 0.84F, 0.99F };
  private static final float WALL_HEIGHT = 4;

  private record Slice(Eruption eruption, long start) {}

  private static final List<Slice> SLICES = new ArrayList<>();

  public static void add(Eruption eruption) {
    SLICES.add(
      new Slice(eruption, Minecraft.getInstance().level.getGameTime())
    );
  }

  @SubscribeEvent
  static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
    SLICES.clear();
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    ClientLevel level = Minecraft.getInstance().level;
    if (level == null || SLICES.isEmpty()) return;
    SLICES.removeIf(slice -> {
      long burning = level.getGameTime() - slice.start - slice.eruption.warning;
      if (burning >= 0) sparks(level, slice.eruption);
      return burning > Eruption.BURNING;
    });
  }

  private static void sparks(ClientLevel level, Eruption slice) {
    RandomSource random = level.random;
    for (int i = 0; i < 8; i++) {
      Vec3 at = slice.center.add(
        Vec3.directionFromRotation(
          0,
          slice.from + random.nextFloat() * slice.width
        ).scale(Math.sqrt(random.nextFloat()) * slice.radius)
      );
      level.addParticle(
        ModParticles.of(slice.realm, i % 2 == 0 ? "wisp" : "spark"),
        at.x,
        at.y + 0.1,
        at.z,
        0,
        0.12 + random.nextFloat() * 0.25,
        0
      );
    }
  }

  @SubscribeEvent
  static void onRender(RenderLevelStageEvent event) {
    if (
      SLICES.isEmpty() ||
      event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
    ) return;
    Minecraft mc = Minecraft.getInstance();
    MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
    float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    Vec3 camera = event.getCamera().getPosition();
    PoseStack pose = event.getPoseStack();
    for (Slice slice : SLICES) {
      Eruption eruption = slice.eruption;
      float age = mc.level.getGameTime() - slice.start + partial;
      Vec3 at = eruption.center.subtract(camera);
      pose.pushPose();
      pose.translate(at.x, at.y + 0.04, at.z);
      floor(
        pose.last(),
        buffers.getBuffer(RenderType.entityTranslucentEmissive(FLOOR)),
        eruption,
        age
      );
      if (age > eruption.warning) {
        walls(
          pose.last(),
          buffers.getBuffer(RenderType.entityTranslucentEmissive(LIGHT)),
          eruption,
          age - eruption.warning
        );
      }
      pose.popPose();
    }
    buffers.endBatch(RenderType.entityTranslucentEmissive(FLOOR));
    buffers.endBatch(RenderType.entityTranslucentEmissive(LIGHT));
  }

  /** It fills up from the middle: when the light is at the edge, it burns. */
  private static void floor(
    PoseStack.Pose pose,
    VertexConsumer buffer,
    Eruption slice,
    float age
  ) {
    float filled = Mth.clamp(age / slice.warning, 0, 1);
    float burning = age - slice.warning;
    float fade = Mth.clamp(age / 6, 0, 1);
    float bright =
      burning > 0
        ? 1 - burning / (Eruption.BURNING + 1)
        : 0.55F + 0.1F * Mth.sin(age * 0.7F);
    ring(pose, buffer, slice, 0, filled, bright * fade);
    if (filled < 1) ring(pose, buffer, slice, filled, 1, 0.2F * fade);
  }

  private static void ring(
    PoseStack.Pose pose,
    VertexConsumer buffer,
    Eruption slice,
    float inner,
    float outer,
    float alpha
  ) {
    int color = FastColor.ARGB32.color(
      (int) (Mth.clamp(alpha, 0, 1) * 255),
      slice.realm.light()
    );
    float step = slice.width / STEPS;
    for (int i = 0; i < STEPS; i++) {
      float a = slice.from + i * step;
      point(pose, buffer, slice, a, inner, color);
      point(pose, buffer, slice, a, outer, color);
      point(pose, buffer, slice, a + step, outer, color);
      point(pose, buffer, slice, a + step, inner, color);
    }
  }

  // The pattern lies flat on the floor, two blocks for every repeat.
  private static void point(
    PoseStack.Pose pose,
    VertexConsumer buffer,
    Eruption slice,
    float yaw,
    float far,
    int color
  ) {
    Vec3 at = Vec3.directionFromRotation(0, yaw).scale(far * slice.radius);
    vertex(
      pose,
      buffer,
      (float) at.x,
      0,
      (float) at.z,
      (float) at.x / 4,
      (float) at.z / 4,
      color
    );
  }

  /** Curtains of light, one behind the other. */
  private static void walls(
    PoseStack.Pose pose,
    VertexConsumer buffer,
    Eruption slice,
    float age
  ) {
    for (int i = 0; i < WALLS.length; i++) {
      float own = age - i * 2.5F;
      if (own <= 0) continue;
      float rise = 1 - (float) Math.pow(1 - Math.min(1, own / 7), 3);
      float alpha = Mth.clamp((Eruption.BURNING - age) / 16, 0, 1);
      int bottom = FastColor.ARGB32.color(
        (int) (alpha * 230),
        slice.realm.light()
      );
      int top = FastColor.ARGB32.color(0, slice.realm.light());
      float far = WALLS[i] * slice.radius;
      float high = rise * WALL_HEIGHT * (0.8F + (i % 3) * 0.2F);
      float step = slice.width / STEPS;
      float along = (far * step * Mth.DEG_TO_RAD) / 4;
      float flow = age * 0.05F;
      for (int k = 0; k < STEPS; k++) {
        Vec3 a = Vec3.directionFromRotation(0, slice.from + k * step).scale(
          far
        );
        Vec3 b = Vec3.directionFromRotation(
          0,
          slice.from + (k + 1) * step
        ).scale(far);
        float u = k * along + i * 0.37F;
        wallPoint(pose, buffer, a, 0, u, 1 + flow, bottom);
        wallPoint(pose, buffer, b, 0, u + along, 1 + flow, bottom);
        wallPoint(pose, buffer, b, high, u + along, flow, top);
        wallPoint(pose, buffer, a, high, u, flow, top);
      }
    }
  }

  private static void wallPoint(
    PoseStack.Pose pose,
    VertexConsumer buffer,
    Vec3 at,
    float y,
    float u,
    float v,
    int color
  ) {
    vertex(pose, buffer, (float) at.x, y, (float) at.z, u, v, color);
  }

  private static void vertex(
    PoseStack.Pose pose,
    VertexConsumer buffer,
    float x,
    float y,
    float z,
    float u,
    float v,
    int color
  ) {
    buffer
      .addVertex(pose, x, y, z)
      .setColor(color)
      .setUv(u, v)
      .setOverlay(OverlayTexture.NO_OVERLAY)
      .setLight(LightTexture.FULL_BRIGHT)
      .setNormal(pose, 0, 1, 0);
  }

  private EruptionClient() {}
}
