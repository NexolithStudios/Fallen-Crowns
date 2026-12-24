package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.Marks;
import com.nexolith.fallencrowns.quest.Townsfolk;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TownsfolkRenderer extends GeoEntityRenderer<Townsfolk> {

  private static final int MARK_RANGE = 40;
  private static final float MARK = 0.62F;

  public TownsfolkRenderer(
    EntityRendererProvider.Context context,
    String role
  ) {
    super(
      context,
      new DefaultedEntityGeoModel<>(FallenCrowns.id("npc_" + role)) {
        @Override
        public void setCustomAnimations(
          Townsfolk folk,
          long id,
          AnimationState<Townsfolk> state
        ) {
          HeadTurn.apply(getAnimationProcessor().getBone("head"), state, 1);
        }
      }
    );
    shadowRadius = 0.4F;
    addRenderLayer(new GlowLayer<>(this));
  }

  @Override
  public void render(
    Townsfolk folk,
    float yaw,
    float partialTick,
    PoseStack pose,
    MultiBufferSource buffers,
    int light
  ) {
    super.render(folk, yaw, partialTick, pose, buffers, light);
    double far = entityRenderDispatcher.distanceToSqr(folk);
    String mark = far < MARK_RANGE * MARK_RANGE ? Marks.of(folk) : null;
    if (mark != null) drawMark(folk, mark, partialTick, pose, buffers);
  }

  /** It floats above their name and always looks at you. */
  private void drawMark(
    Townsfolk folk,
    String mark,
    float partialTick,
    PoseStack pose,
    MultiBufferSource buffers
  ) {
    float up = Mth.sin((folk.tickCount + partialTick) * 0.1F) * 0.05F;
    pose.pushPose();
    pose.translate(0, folk.getBbHeight() + 0.75F + up, 0);
    pose.mulPose(entityRenderDispatcher.cameraOrientation());
    VertexConsumer buffer = buffers.getBuffer(
      RenderType.entityCutoutNoCull(
        FallenCrowns.id("textures/gui/sprites/mark/" + mark + ".png")
      )
    );
    for (int corner = 0; corner < 4; corner++) {
      int u = corner == 0 || corner == 3 ? 0 : 1;
      int v = corner < 2 ? 1 : 0;
      buffer
        .addVertex(pose.last(), (u - 0.5F) * MARK, (0.5F - v) * MARK, 0)
        .setColor(-1)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(LightTexture.FULL_BRIGHT)
        .setNormal(pose.last(), 0, 1, 0);
    }
    pose.popPose();
  }
}
