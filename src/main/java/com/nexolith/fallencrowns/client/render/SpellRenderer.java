package com.nexolith.fallencrowns.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** One renderer for all spells, since the entity knows which one it is. */
public class SpellRenderer extends GeoEntityRenderer<SpellEntity> {

  public SpellRenderer(EntityRendererProvider.Context context) {
    super(context, new Model());
    addRenderLayer(new GlowLayer<>(this));
  }

  @Override
  protected void applyRotations(
    SpellEntity spell,
    PoseStack pose,
    float age,
    float yaw,
    float partialTick,
    float scale
  ) {
    pose.scale(spell.size(), spell.size(), spell.size());
    pose.mulPose(Axis.YP.rotationDegrees(180 - spell.getYRot()));
    if (spell.spell().kind != Spell.Kind.BOLT) return;
    float middle = spell.getBbHeight() / 2;
    pose.translate(0, middle, 0);
    pose.mulPose(Axis.XP.rotationDegrees(-spell.getXRot()));
    pose.translate(0, -middle, 0);
  }

  // Magic lights itself.
  @Override
  protected int getBlockLightLevel(SpellEntity spell, BlockPos pos) {
    return 15;
  }

  @Override
  public RenderType getRenderType(
    SpellEntity spell,
    ResourceLocation texture,
    @Nullable MultiBufferSource buffers,
    float partialTick
  ) {
    return RenderType.entityTranslucent(texture);
  }

  private static final class Model extends GeoModel<SpellEntity> {

    @Override
    public ResourceLocation getModelResource(SpellEntity spell) {
      return FallenCrowns.id(
        "geo/entity/spell/" + spell.spell().id + ".geo.json"
      );
    }

    @Override
    public ResourceLocation getTextureResource(SpellEntity spell) {
      return FallenCrowns.id(
        "textures/entity/spell/" + spell.texture() + ".png"
      );
    }

    @Override
    public ResourceLocation getAnimationResource(SpellEntity spell) {
      return FallenCrowns.id(
        "animations/entity/spell/" + spell.spell().id + ".animation.json"
      );
    }
  }
}
