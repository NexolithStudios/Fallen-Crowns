package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.RealmArmorItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class RealmArmorRenderer extends GeoArmorRenderer<RealmArmorItem> {

  public RealmArmorRenderer(@Nullable Realm realm) {
    super(
      new DefaultedItemGeoModel<>(
        FallenCrowns.id(
          "armor/" + (realm == null ? "wayfarer" : realm.metal) + "_armor"
        )
      )
    );
    addRenderLayer(new GlowLayer<>(this));
  }
}
