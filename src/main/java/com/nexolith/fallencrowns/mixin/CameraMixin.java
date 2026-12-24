package com.nexolith.fallencrowns.mixin;

import com.nexolith.fallencrowns.client.MountClient;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Films have their own camera, and riders one that sees more. */
@Mixin(Camera.class)
abstract class CameraMixin {

  @Shadow
  private boolean detached;

  @Shadow
  protected abstract void setPosition(Vec3 pos);

  @Shadow
  protected abstract void setRotation(float yRot, float xRot, float roll);

  @Shadow
  private Vec3 position;

  @Inject(
    method = "setup",
    at = @At(
      value = "INVOKE",
      target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"
    )
  )
  private void fallencrowns$lookOverYourMount(
    BlockGetter level,
    Entity entity,
    boolean detached,
    boolean thirdPersonReverse,
    float partialTick,
    CallbackInfo info
  ) {
    float lift = MountClient.cameraLift(partialTick);
    if (lift < 0.05F) return;
    Vec3 up = position.add(0, lift + 0.3, 0);
    Vec3 free = level
      .clip(
        new ClipContext(
          position,
          up,
          ClipContext.Block.VISUAL,
          ClipContext.Fluid.NONE,
          entity
        )
      )
      .getLocation();
    setPosition(free.add(0, -0.3, 0));
  }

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
