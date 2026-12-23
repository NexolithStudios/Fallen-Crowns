package com.nexolith.fallencrowns.client.render;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.data.EntityModelData;

final class HeadTurn {

  /** Looks around on top of whatever the animation does with the head. */
  static void apply(
    @Nullable GeoBone head,
    AnimationState<?> state,
    float strength
  ) {
    if (head == null) return;
    EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
    float turn = strength * Mth.DEG_TO_RAD;
    head.setRotX(head.getRotX() + data.headPitch() * turn);
    head.setRotY(head.getRotY() + data.netHeadYaw() * turn);
    head.resetStateChanges(); // or it would add up every frame
  }

  private HeadTurn() {}
}
