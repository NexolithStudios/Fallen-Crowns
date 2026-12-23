package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.RealmArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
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

  // Two capes on one back would be too many, so a cloak covers this one.
  @Override
  protected void applyBoneVisibilityBySlot(EquipmentSlot slot) {
    super.applyBoneVisibilityBySlot(slot);
    boolean covered =
      getCurrentEntity() instanceof Player player &&
      !CloakLayer.worn(player).isEmpty();
    getGeoModel()
      .getBone("cape")
      .ifPresent(cape -> {
        cape.setHidden(covered);
        cape.setChildrenHidden(covered);
      });
  }
}
