package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.client.cutscene.CutsceneClient;
import com.nexolith.fallencrowns.entity.FirstKing;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.entity.RealmMob;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import software.bernie.geckolib.animation.AnimationProcessor;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

public class MobRenderer extends GeoEntityRenderer<RealmMob> {

  private static final Set<String> SEE_THROUGH = Set.of(
    "ember_imp",
    "abyssal_angler",
    "drowned_queen",
    "frost_wraith",
    "rime_colossus",
    "dune_scarab",
    "sand_wraith",
    "sun_tyrant",
    "hollow_acolyte",
    "hollow_sovereign"
  );

  private static final Set<String> OWN_LIGHTS = Set.of(
    "throne",
    "entrance",
    "death"
  );

  private static final int FILM_LIGHT = 12;
  private static final int HALO_LIGHT = 13;
  private static final int GHOST_ALPHA = 130;
  private static final int GHOST_FADE_TICKS = 10;

  public MobRenderer(EntityRendererProvider.Context context, MobKind kind) {
    super(context, new Model(kind));
    shadowRadius = kind.width * 0.55F;
    addRenderLayer(new GlowLayer<>(this));
  }

  @Override
  public boolean shouldRender(
    RealmMob mob,
    Frustum frustum,
    double x,
    double y,
    double z
  ) {
    return !mob.isAway() && super.shouldRender(mob, frustum, x, y, z);
  }

  // Ghosts are pale, have the color of their realm and throw no shadow.
  @Override
  public Color getRenderColor(RealmMob mob, float partialTick, int light) {
    if (!mob.isEcho()) return super.getRenderColor(mob, partialTick, light);
    float shown = Math.min(1, (mob.tickCount + partialTick) / GHOST_FADE_TICKS);
    int color = FastColor.ARGB32.lerp(0.6F, -1, mob.realm().light());
    return Color.ofARGB(
      (int) (shown * GHOST_ALPHA),
      FastColor.ARGB32.red(color),
      FastColor.ARGB32.green(color),
      FastColor.ARGB32.blue(color)
    );
  }

  @Override
  protected float getShadowRadius(RealmMob mob) {
    return mob.isEcho() ? 0 : super.getShadowRadius(mob);
  }

  // They have their own death animation, so they don't tip over.
  @Override
  protected float getDeathMaxRotation(RealmMob mob) {
    return 0;
  }

  // Bosses are so tall that their eyes are far away from the lamps.
  @Override
  protected int getBlockLightLevel(RealmMob mob, BlockPos pos) {
    int light = Math.max(
      super.getBlockLightLevel(mob, pos),
      super.getBlockLightLevel(mob, mob.blockPosition())
    );
    if (mob instanceof FirstKing) return Math.max(light, HALO_LIGHT);
    return CutsceneClient.isStar(mob) ? Math.max(light, FILM_LIGHT) : light;
  }

  @Override
  public int getPackedOverlay(RealmMob mob, float u, float partialTick) {
    return OverlayTexture.pack(
      OverlayTexture.u(u),
      OverlayTexture.v(mob.hurtTime > 0 && mob.deathTime == 0)
    );
  }

  private static final class Model extends DefaultedEntityGeoModel<RealmMob> {

    private final ResourceLocation enraged;
    private final float headTurn;
    private final boolean seeThrough;

    Model(MobKind kind) {
      super(FallenCrowns.id(kind.id));
      enraged = buildFormattedTexturePath(
        FallenCrowns.id(kind.id + "_enraged")
      );
      headTurn = kind.rank == Rank.MOB ? 1 : 0.6F;
      seeThrough = SEE_THROUGH.contains(kind.id);
    }

    @Override
    public RenderType getRenderType(RealmMob mob, ResourceLocation texture) {
      if (mob.isEcho()) return RenderType.entityTranslucentEmissive(texture);
      return seeThrough
        ? RenderType.entityTranslucent(texture)
        : super.getRenderType(mob, texture);
    }

    @Override
    public ResourceLocation getTextureResource(RealmMob mob) {
      return mob.isEnraged() && GlowLayer.exists(enraged)
        ? enraged
        : super.getTextureResource(mob);
    }

    @Override
    public void setCustomAnimations(
      RealmMob mob,
      long id,
      AnimationState<RealmMob> state
    ) {
      if (mob instanceof FirstKing king) shine(king, state);
      if (mob.isAttacking() || mob.isDormant() || mob.isDeadOrDying()) return;
      HeadTurn.apply(getAnimationProcessor().getBone("head"), state, headTurn);
    }

    // The halo of the First King: the realm he called shines, and all of them
    // do once he is angry. Some clips move the lights by themselves.
    private void shine(FirstKing king, AnimationState<RealmMob> state) {
      AnimationProcessor.QueuedAnimation clip = state
        .getController()
        .getCurrentAnimation();
      boolean own =
        clip != null && OWN_LIGHTS.contains(clip.animation().name());
      for (Realm realm : Realm.values()) {
        GeoBone ray = getAnimationProcessor().getBone(
          "ray" + (realm.ordinal() + 1)
        );
        if (ray == null) continue;
        boolean called = king.called() == realm;
        ray.setHidden(!own && !called && !king.isEnraged());
        if (own) continue;
        float size = called ? 1.4F : 0.95F;
        ray.setScaleX(size);
        ray.setScaleY(size);
        ray.setScaleZ(size);
      }
    }
  }
}
