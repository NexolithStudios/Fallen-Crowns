package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.client.render.MagicItemRenderer;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** What staves and tomes share: an animated model and a cast animation. */
public abstract class GeoMagicItem extends Item implements GeoItem {

  private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(
    "idle"
  );

  public final Realm realm;
  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  protected GeoMagicItem(Realm realm, Properties properties) {
    super(properties);
    this.realm = realm;
    GeoItem.registerSyncedAnimatable(this);
  }

  protected void playCast(ServerPlayer player, ItemStack stack) {
    long id = GeoItem.getOrAssignId(stack, player.serverLevel());
    triggerAnim(player, id, "main", "cast");
  }

  @Override
  public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
    consumer.accept(
      new GeoRenderProvider() {
        private MagicItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
          if (renderer == null) {
            renderer = new MagicItemRenderer(GeoMagicItem.this);
          }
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
      new AnimationController<>(this, "main", 3, state ->
        state.setAndContinue(IDLE)
      )
        .triggerableAnim("cast", RawAnimation.begin().thenPlay("cast"))
        // The marks in the animation files are only notes.
        .setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
