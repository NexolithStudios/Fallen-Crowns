package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.SpiritWolf;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/** A rimefang made of light. It fades in when called and out at the end. */
public class SpiritWolfRenderer extends GeoEntityRenderer<SpiritWolf> {

  private static final float FADE_TICKS = 15;

  public SpiritWolfRenderer(EntityRendererProvider.Context context) {
    super(
      context,
      new DefaultedEntityGeoModel<SpiritWolf>(
        FallenCrowns.id("rimefang")
      ).withAltTexture(FallenCrowns.id("spirit_wolf"))
    );
    withScale(0.85F);
  }

  @Override
  public RenderType getRenderType(
    SpiritWolf wolf,
    ResourceLocation texture,
    @Nullable MultiBufferSource buffers,
    float partialTick
  ) {
    return RenderType.entityTranslucentEmissive(texture);
  }

  @Override
  public Color getRenderColor(
    SpiritWolf wolf,
    float partialTick,
    int packedLight
  ) {
    float age = wolf.tickCount + partialTick;
    float left = SpiritWolf.LIFETIME - age;
    float shown = Mth.clamp(Math.min(age, left) / FADE_TICKS, 0, 1);
    return Color.ofRGBA(1, 1, 1, shown);
  }

  @Override
  protected int getBlockLightLevel(SpiritWolf wolf, BlockPos pos) {
    return LightTexture.block(LightTexture.FULL_BRIGHT);
  }
}
