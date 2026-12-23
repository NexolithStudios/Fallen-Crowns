package com.nexolith.fallencrowns.mixin;

import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Your steps don't shake the camera of a film. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {

  @Inject(
    method = { "bobView", "bobHurt" },
    at = @At("HEAD"),
    cancellable = true
  )
  private void fallencrowns$steady(CallbackInfo info) {
    if (CutsceneClient.isPlaying()) info.cancel();
  }
}
