package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.client.render.RealmArmorRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

/** All nine armor sets. Wayfarer armor has no realm. */
public class RealmArmorItem extends ArmorItem implements GeoItem {

  private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(
    "idle"
  );
  private static final RawAnimation MOVE = RawAnimation.begin().thenLoop(
    "move"
  );

  @Nullable
  public final Realm realm;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  public RealmArmorItem(
    @Nullable Realm realm,
    Holder<ArmorMaterial> material,
    Type type,
    Properties properties
  ) {
    super(material, type, properties);
    this.realm = realm;
  }

  @Override
  public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
    consumer.accept(
      new GeoRenderProvider() {
        private GeoArmorRenderer<?> renderer;

        @Override
        public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(
          @Nullable T livingEntity,
          ItemStack itemStack,
          @Nullable EquipmentSlot equipmentSlot,
          @Nullable HumanoidModel<T> original
        ) {
          if (renderer == null) renderer = new RealmArmorRenderer(realm);
          return renderer;
        }
      }
    );
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "cape", 6, state -> {
        Entity wearer = state.getData(DataTickets.ENTITY);
        boolean moving =
          wearer instanceof LivingEntity living &&
          living.walkAnimation.speed() > 0.2F;
        return state.setAndContinue(moving && hasCape() ? MOVE : IDLE);
      })
    );
  }

  // Tidesilver and stormsteel have none, so there is nothing to swing.
  private boolean hasCape() {
    return realm != Realm.TIDE && realm != Realm.STORM;
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    if (realm == null) return;
    lines.add(
      Component.translatable("tooltip.fallencrowns.full_set").withStyle(
        ChatFormatting.GRAY
      )
    );
    lines.add(
      Component.translatable("tooltip.fallencrowns.set." + realm.id).withColor(
        realm.color
      )
    );
  }
}
