package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.quest.TownGuard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TownGuardRenderer extends GeoEntityRenderer<TownGuard> {

  public TownGuardRenderer(EntityRendererProvider.Context context) {
    super(
      context,
      new DefaultedEntityGeoModel<>(FallenCrowns.id("npc_guard")) {
        @Override
        public void setCustomAnimations(
          TownGuard guard,
          long id,
          AnimationState<TownGuard> state
        ) {
          if (guard.isDeadOrDying()) return;
          HeadTurn.apply(getAnimationProcessor().getBone("head"), state, 1);
        }
      }
    );
    shadowRadius = 0.4F;
  }

  // It has its own death animation, so it doesn't tip over.
  @Override
  protected float getDeathMaxRotation(TownGuard guard) {
    return 0;
  }
}
