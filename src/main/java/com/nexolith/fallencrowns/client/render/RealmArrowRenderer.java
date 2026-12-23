package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.RealmArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RealmArrowRenderer extends ArrowRenderer<RealmArrow> {

  public RealmArrowRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  @Override
  public ResourceLocation getTextureLocation(RealmArrow arrow) {
    return FallenCrowns.id(
      "textures/entity/projectiles/" + arrow.metal() + "_arrow.png"
    );
  }
}
