package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.client.render.RealmArmorRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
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

/** All ten armor sets. The first and the last one have no realm. */
public class RealmArmorItem extends ArmorItem implements GeoItem {

  private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(
    "idle"
  );
  private static final RawAnimation MOVE = RawAnimation.begin().thenLoop(
    "move"
  );

  /** What the names of its items start with. */
  public final String set;

  @Nullable
  public final Realm realm;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  public RealmArmorItem(
    String set,
    @Nullable Realm realm,
    Type type,
    Properties properties
  ) {
    super(ArmorSets.of(set), type, properties);
    this.set = set;
    this.realm = realm;
  }

  public boolean isCrownforged() {
    return set.equals(ArmorSets.CROWNFORGED);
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
          if (renderer == null) renderer = new RealmArmorRenderer(set);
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
    boolean last = isCrownforged();
    if (realm == null && !last) return;
    lines.add(
      Component.translatable("tooltip.fallencrowns.full_set").withStyle(
        ChatFormatting.GRAY
      )
    );
    lines.add(
      Component.translatable(
        "tooltip.fallencrowns.set." + (last ? set : realm.id)
      ).withColor(last ? 0xFFC860 : realm.color)
    );
  }
}
