package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.entity.CrownGateBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/** The crowns sit on the points of the ring, and only those points shine. */
public class CrownGateRenderer extends GeoBlockRenderer<CrownGateBlockEntity> {

  private static final String CROWN = "crown";

  public CrownGateRenderer() {
    super(new Model());
    addRenderLayer(new GlowLayer<>(this));
    addRenderLayer(new Crowns(this));
  }

  // Much bigger than its own block, so it has to stay visible for longer.
  @Override
  public AABB getRenderBoundingBox(CrownGateBlockEntity gate) {
    return new AABB(gate.getBlockPos()).inflate(3, 0, 3).expandTowards(0, 6, 0);
  }

  private static final class Model
    extends DefaultedBlockGeoModel<CrownGateBlockEntity>
  {

    Model() {
      super(FallenCrowns.id("crown_gate"));
    }

    @Override
    public RenderType getRenderType(
      CrownGateBlockEntity gate,
      ResourceLocation texture
    ) {
      return RenderType.entityTranslucent(texture);
    }

    @Override
    public void setCustomAnimations(
      CrownGateBlockEntity gate,
      long id,
      AnimationState<CrownGateBlockEntity> state
    ) {
      for (Realm realm : Realm.values()) {
        GeoBone gem = getAnimationProcessor().getBone(
          "gem" + (realm.ordinal() + 1)
        );
        if (gem != null) gem.setHidden(gate.crown(realm).isEmpty());
      }
    }
  }

  private static final class Crowns
    extends BlockAndItemGeoLayer<CrownGateBlockEntity>
  {

    Crowns(CrownGateRenderer renderer) {
      super(renderer);
    }

    @Nullable
    @Override
    protected ItemStack getStackForBone(
      GeoBone bone,
      CrownGateBlockEntity gate
    ) {
      if (!bone.getName().startsWith(CROWN)) return null;
      int number = Integer.parseInt(bone.getName().substring(CROWN.length()));
      return gate.crown(Realm.byIndex(number - 1));
    }

    @Override
    protected ItemDisplayContext getTransformTypeForStack(
      GeoBone bone,
      ItemStack stack,
      CrownGateBlockEntity gate
    ) {
      return ItemDisplayContext.FIXED;
    }

    @Override
    protected void renderStackForBone(
      PoseStack pose,
      GeoBone bone,
      ItemStack stack,
      CrownGateBlockEntity gate,
      MultiBufferSource buffers,
      float partialTick,
      int light,
      int overlay
    ) {
      float time = (gate.getLevel().getGameTime() % 36000) + partialTick;
      pose.pushPose();
      pose.translate(0, 0.32, 0);
      pose.mulPose(Axis.YP.rotationDegrees(time));
      super.renderStackForBone(
        pose,
        bone,
        stack,
        gate,
        buffers,
        partialTick,
        light,
        overlay
      );
      pose.popPose();
    }
  }
}
