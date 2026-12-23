package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.trinket.Trinket;
import com.nexolith.fallencrowns.trinket.TrinketItem;
import com.nexolith.fallencrowns.trinket.Trinkets;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The cloak a player wears. It swings like a cape and bends in the middle. */
public class CloakLayer
  extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>
{

  public static final ModelLayerLocation MODEL = new ModelLayerLocation(
    FallenCrowns.id("cloak"),
    "main"
  );

  private final ModelPart mantle;
  private final ModelPart upper;
  private final ModelPart lower;

  public CloakLayer(
    RenderLayerParent<
      AbstractClientPlayer,
      PlayerModel<AbstractClientPlayer>
    > parent,
    EntityModelSet models
  ) {
    super(parent);
    ModelPart root = models.bakeLayer(MODEL);
    mantle = root.getChild("mantle");
    upper = root.getChild("upper");
    lower = upper.getChild("lower");
  }

  public static LayerDefinition model() {
    MeshDefinition mesh = new MeshDefinition();
    PartDefinition root = mesh.getRoot();
    root.addOrReplaceChild(
      "mantle",
      CubeListBuilder.create()
        .texOffs(0, 0)
        .addBox(-5.5F, -0.6F, -3, 11, 4, 6, new CubeDeformation(0.6F)),
      PartPose.ZERO
    );
    root
      .addOrReplaceChild(
        "upper",
        CubeListBuilder.create().texOffs(0, 10).addBox(-5.5F, 0, 0, 11, 9, 1),
        PartPose.offset(0, 0, 3)
      )
      .addOrReplaceChild(
        "lower",
        CubeListBuilder.create().texOffs(24, 10).addBox(-6, 0, 0, 12, 9, 1),
        PartPose.offset(0, 9, 0)
      );
    return LayerDefinition.create(mesh, 64, 32);
  }

  /** The cloak in the player's cloak slot, or an empty stack. */
  static ItemStack worn(Player player) {
    List<ItemStack> worn = Trinkets.of(player);
    int slot = Trinkets.SLOTS.indexOf(Trinket.Slot.CLOAK);
    return slot < worn.size() ? worn.get(slot) : ItemStack.EMPTY;
  }

  @Override
  public void render(
    PoseStack pose,
    MultiBufferSource buffers,
    int light,
    AbstractClientPlayer player,
    float walked,
    float walkSpeed,
    float partialTick,
    float age,
    float headYaw,
    float headPitch
  ) {
    if (
      player.isInvisible() ||
      !(worn(player).getItem() instanceof TrinketItem cloak)
    ) return;
    swing(player, partialTick);
    ResourceLocation texture = texture(cloak.trinket);
    VertexConsumer buffer = buffers.getBuffer(
      RenderType.entityCutoutNoCull(texture)
    );
    pose.pushPose();
    getParentModel().body.translateAndRotate(pose);
    mantle.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
    upper.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
    pose.popPose();
  }

  private static ResourceLocation texture(Trinket trinket) {
    String name = trinket.id.replace("_cloak", "");
    return FallenCrowns.id("textures/entity/cloak/" + name + ".png");
  }

  // Minecraft already works out how far a cape lags behind.
  private void swing(AbstractClientPlayer player, float partialTick) {
    double x =
      Mth.lerp(partialTick, player.xCloakO, player.xCloak) -
      Mth.lerp(partialTick, player.xo, player.getX());
    double y =
      Mth.lerp(partialTick, player.yCloakO, player.yCloak) -
      Mth.lerp(partialTick, player.yo, player.getY());
    double z =
      Mth.lerp(partialTick, player.zCloakO, player.zCloak) -
      Mth.lerp(partialTick, player.zo, player.getZ());
    float yaw =
      Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot) *
      Mth.DEG_TO_RAD;
    float back = Mth.clamp(
      (float) (x * Mth.sin(yaw) - z * Mth.cos(yaw)) * 100,
      0,
      130
    );
    float side = Mth.clamp(
      (float) (-x * Mth.cos(yaw) - z * Mth.sin(yaw)) * 100,
      -20,
      20
    );
    float lift = Mth.clamp((float) y * 10, -6, 40);
    float steps =
      Mth.sin(Mth.lerp(partialTick, player.walkDistO, player.walkDist) * 6) *
      32 *
      Mth.lerp(partialTick, player.oBob, player.bob);
    float breath = Mth.sin((player.tickCount + partialTick) * 0.06F) * 1.4F;

    float turn = 5 + back / 2.4F + lift + steps + breath;
    if (player.isCrouching()) turn -= 12; // the back is bent already
    upper.xRot = Math.max(2, turn) * Mth.DEG_TO_RAD;
    upper.zRot = (side / 2) * Mth.DEG_TO_RAD;
    // The hem hangs down a little more than the rest.
    lower.xRot = (-turn * 0.28F + breath) * Mth.DEG_TO_RAD;
  }
}
