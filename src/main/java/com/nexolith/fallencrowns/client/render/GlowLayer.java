package com.nexolith.fallencrowns.client.render;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The normal glow layer, but skipped where the art has no glow mask. */
final class GlowLayer<T extends GeoAnimatable> extends AutoGlowingGeoLayer<T> {

  private static final Map<ResourceLocation, Boolean> KNOWN = new HashMap<>();

  GlowLayer(GeoRenderer<T> renderer) {
    super(renderer);
  }

  @Nullable
  @Override
  protected RenderType getRenderType(
    T animatable,
    @Nullable MultiBufferSource buffers
  ) {
    ResourceLocation mask = getTextureResource(animatable).withPath(path ->
      path.replace(".png", "_glowmask.png")
    );
    return exists(mask) ? super.getRenderType(animatable, buffers) : null;
  }

  /** Whether the art pack has this texture. */
  static boolean exists(ResourceLocation texture) {
    return KNOWN.computeIfAbsent(texture, path ->
      Minecraft.getInstance().getResourceManager().getResource(path).isPresent()
    );
  }
}
