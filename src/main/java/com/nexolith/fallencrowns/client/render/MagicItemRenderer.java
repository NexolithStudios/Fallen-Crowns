package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.item.GeoMagicItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** Staves and tomes. */
public class MagicItemRenderer extends GeoItemRenderer<GeoMagicItem> {

  public MagicItemRenderer(GeoMagicItem item) {
    super(item);
    addRenderLayer(new GlowLayer<>(this));
  }

  // The gems are glass.
  @Override
  public RenderType getRenderType(
    GeoMagicItem item,
    ResourceLocation texture,
    @Nullable MultiBufferSource buffers,
    float partialTick
  ) {
    return RenderType.entityTranslucent(texture);
  }
}
