package com.nexolith.fallencrowns.mixin;

import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A film has its own camera, and with it you see yourself. */
@Mixin(Camera.class)
abstract class CameraMixin {

  @Shadow
  private boolean detached;

  @Shadow
  protected abstract void setPosition(Vec3 pos);

  @Shadow
  protected abstract void setRotation(float yRot, float xRot, float roll);

  @Inject(method = "setup", at = @At("TAIL"))
  private void fallencrowns$film(
    BlockGetter level,
    Entity entity,
    boolean detached,
    boolean thirdPersonReverse,
    float partialTick,
    CallbackInfo info
  ) {
    CutsceneClient.Frame frame = CutsceneClient.frame(partialTick);
    if (frame == null) return;
    this.detached = frame.showsPlayer();
    setRotation(frame.yaw(), frame.pitch(), frame.roll());
    setPosition(frame.pos());
  }
}
