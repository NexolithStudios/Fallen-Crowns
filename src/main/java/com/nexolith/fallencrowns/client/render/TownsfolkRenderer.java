package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.quest.Townsfolk;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TownsfolkRenderer extends GeoEntityRenderer<Townsfolk> {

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
}
