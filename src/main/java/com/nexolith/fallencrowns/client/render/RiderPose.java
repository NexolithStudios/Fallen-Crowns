package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.mount.Mount;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Keeps riders in the saddle while their mount leans, dives and flaps. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
final class RiderPose {

  @SubscribeEvent(priority = EventPriority.LOWEST)
  static void before(RenderPlayerEvent.Pre event) {
    PoseStack pose = event.getPoseStack();
    pose.pushPose();
    if (!(event.getEntity().getVehicle() instanceof Mount mount)) return;
    float partialTick = event.getPartialTick();
    Vec3 way = mount
      .getPosition(partialTick)
      .subtract(event.getEntity().getPosition(partialTick));
    float yaw = Mth.rotLerp(partialTick, mount.yBodyRotO, mount.yBodyRot);
    pose.translate(way.x, way.y, way.z);
    pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
    MountRenderer.lean(mount, pose, partialTick);
    float size = (mount.kind().size * mount.size()) / 16;
    float middle = 28 * size;
    pose.translate(0, middle + mount.swayUp() * size, 0);
    pose.mulPose(Axis.XP.rotation(mount.swayTilt()));
    pose.translate(0, -middle, 0);
    pose.mulPose(Axis.YP.rotationDegrees(yaw - 180));
    pose.translate(-way.x, -way.y, -way.z);
  }

  @SubscribeEvent
  static void after(RenderPlayerEvent.Post event) {
    event.getPoseStack().popPose();
  }

  private RiderPose() {}
}
