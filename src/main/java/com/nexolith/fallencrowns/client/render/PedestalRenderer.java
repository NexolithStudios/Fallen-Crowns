package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.block.entity.PedestalBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** The item floats and turns above the pedestal. */
public class PedestalRenderer
  implements BlockEntityRenderer<PedestalBlockEntity>
{

  private final ItemRenderer items;

  public PedestalRenderer(BlockEntityRendererProvider.Context context) {
    items = context.getItemRenderer();
  }

  @Override
  public void render(
    PedestalBlockEntity pedestal,
    float partialTick,
    PoseStack pose,
    MultiBufferSource buffers,
    int light,
    int overlay
  ) {
    if (pedestal.item().isEmpty()) return;
    float time = (pedestal.getLevel().getGameTime() % 36000) + partialTick;
    pose.pushPose();
    pose.translate(0.5, 1.35 + Mth.sin(time * 0.08F) * 0.06, 0.5);
    pose.mulPose(Axis.YP.rotationDegrees(time * 2));
    pose.scale(1.4F, 1.4F, 1.4F);
    items.renderStatic(
      pedestal.item(),
      ItemDisplayContext.GROUND,
      light,
      overlay,
      pose,
      buffers,
      pedestal.getLevel(),
      0
    );
    pose.popPose();
  }
}
