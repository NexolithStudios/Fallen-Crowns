package com.nexolith.fallencrowns.mixin;

import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Toasts from before a film don't stay in the picture. */
@Mixin(ToastComponent.class)
abstract class ToastComponentMixin {

  @Inject(method = "render", at = @At("HEAD"), cancellable = true)
  private void fallencrowns$hide(GuiGraphics graphics, CallbackInfo info) {
    if (CutsceneClient.isPlaying()) info.cancel();
  }
}
