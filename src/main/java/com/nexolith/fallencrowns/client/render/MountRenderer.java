package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.mount.DragonBreed;
import com.nexolith.fallencrowns.mount.Mount;
import com.nexolith.fallencrowns.mount.MountKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Draws everything you can ride, with its saddle and at its age. */
public class MountRenderer<T extends Mount> extends GeoEntityRenderer<T> {

  public MountRenderer(EntityRendererProvider.Context context, MountKind kind) {
    super(context, new Model<>(kind));
    addRenderLayer(new GlowLayer<>(this));
  }

  // The films belong to the heroes and the boss.
  @Override
  public boolean shouldRender(
    T mount,
    Frustum frustum,
    double x,
    double y,
    double z
  ) {
    return (
      !CutsceneClient.isPlaying() && super.shouldRender(mount, frustum, x, y, z)
    );
  }

  @Override
  public void render(
    T mount,
    float yaw,
    float partialTick,
    PoseStack pose,
    MultiBufferSource buffers,
    int light
  ) {
    shadowRadius = mount.getBbWidth() * 0.6F;
    super.render(mount, yaw, partialTick, pose, buffers, light);
  }

  @Override
  public void scaleModelForRender(
    float width,
    float height,
    PoseStack pose,
    T mount,
    BakedGeoModel model,
    boolean again,
    float partialTick,
    int light,
    int overlay
  ) {
    float size = mount.kind().size * mount.size();
    super.scaleModelForRender(
      width * size,
      height * size,
      pose,
      mount,
      model,
      again,
      partialTick,
      light,
      overlay
    );
  }

  @Override
  protected void applyRotations(
    T mount,
    PoseStack pose,
    float age,
    float yaw,
    float partialTick,
    float scale
  ) {
    super.applyRotations(mount, pose, age, yaw, partialTick, scale);
    lean(mount, pose, partialTick);
  }

  /** Into the curve and down the slope, around the middle of its body. */
  static void lean(Mount mount, PoseStack pose, float partialTick) {
    float middle = mount.getBbHeight() * 0.6F;
    pose.translate(0, middle, 0);
    pose.mulPose(Axis.XP.rotationDegrees(-mount.tilt(partialTick)));
    pose.mulPose(Axis.ZP.rotationDegrees(-mount.roll(partialTick)));
    pose.translate(0, -middle, 0);
  }

  // They have their own death animation, so they don't tip over.
  @Override
  protected float getDeathMaxRotation(T mount) {
    return 0;
  }

  @Override
  public int getPackedOverlay(T mount, float u, float partialTick) {
    return OverlayTexture.pack(
      OverlayTexture.u(u),
      OverlayTexture.v(mount.hurtTime > 0 && mount.deathTime == 0)
    );
  }

  private static final class Model<T extends Mount> extends DefaultedEntityGeoModel<T> {

    private static final ResourceLocation[] SHAPES = dragons(
      "geo/",
      ".geo.json"
    );
    private static final ResourceLocation[] SKINS = dragons(
      "textures/",
      ".png"
    );
    private static final String[] NECK = {
      "neck1",
      "neck2",
      "neck3",
      "neck4",
      "neck5",
      "neck",
      "head",
    };

    private final float neckTurn;

    Model(MountKind kind) {
      super(FallenCrowns.id(kind.id));
      neckTurn = switch (kind.id) {
        case "dragon" -> 0.2F;
        case "frost_bear" -> 0.4F;
        default -> 0.33F;
      };
    }

    private static ResourceLocation[] dragons(String folder, String ending) {
      ResourceLocation[] paths =
        new ResourceLocation[DragonBreed.values().length];
      for (DragonBreed breed : DragonBreed.values()) {
        paths[breed.ordinal()] = FallenCrowns.id(
          folder + "entity/dragon_" + breed.id + ending
        );
      }
      return paths;
    }

    @Override
    public ResourceLocation getModelResource(T mount) {
      return mount instanceof Dragon dragon
        ? SHAPES[dragon.breed().ordinal()]
        : super.getModelResource(mount);
    }

    @Override
    public ResourceLocation getTextureResource(T mount) {
      return mount instanceof Dragon dragon
        ? SKINS[dragon.breed().ordinal()]
        : super.getTextureResource(mount);
    }

    @Override
    public void setCustomAnimations(T mount, long id, AnimationState<T> state) {
      show("saddle", mount.isSaddled());
      show("spines", !mount.isSaddled());
      show("lids", mount.isAsleep());
      if (mount instanceof Dragon dragon) childlike(dragon);
      GeoBone body = getAnimationProcessor().getBone("body");
      if (body != null) mount.sway(body.getPosY(), body.getRotX());
      if (!mount.isAsleep() && !mount.isDeadOrDying()) lookAround(state);
    }

    private void show(String name, boolean shown) {
      GeoBone bone = getAnimationProcessor().getBone(name);
      if (bone != null) bone.setHidden(!shown);
    }

    // Little ones have big heads and short wings.
    private void childlike(Dragon dragon) {
      float grown = Math.min(1, dragon.grown() / (float) Dragon.ADULT_AT);
      scale(getAnimationProcessor().getBone("head"), Mth.lerp(grown, 1.75F, 1));
      float wings = Mth.lerp(grown, 0.7F, 1);
      scale(getAnimationProcessor().getBone("wing_r"), wings);
      scale(getAnimationProcessor().getBone("wing_l"), wings);
    }

    private static void scale(@Nullable GeoBone bone, float size) {
      if (bone != null) bone.updateScale(size, size, size);
    }

    // The whole neck turns, each part a little.
    private void lookAround(AnimationState<T> state) {
      EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
      float turn = neckTurn * Mth.DEG_TO_RAD;
      for (String name : NECK) {
        GeoBone bone = getAnimationProcessor().getBone(name);
        if (bone == null) continue;
        bone.setRotY(bone.getRotY() + data.netHeadYaw() * turn);
        if (name.equals("head")) {
          bone.setRotX(
            bone.getRotX() + data.headPitch() * 0.4F * Mth.DEG_TO_RAD
          );
        }
        bone.resetStateChanges(); // or it would add up every frame
      }
    }
  }
}
