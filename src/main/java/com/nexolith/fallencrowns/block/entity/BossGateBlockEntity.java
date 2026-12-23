package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.BossGateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BossGateBlockEntity extends BlockEntity implements GeoBlockEntity {

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private Realm realm = Realm.HOLD;

  public BossGateBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.GATE.get(), pos, state);
  }

  /** Decides which key opens it. */
  public Realm realm() {
    return realm;
  }

  public void setRealm(Realm realm) {
    this.realm = realm;
    setChanged();
  }

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    tag.putInt("Realm", realm.ordinal());
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    realm = Realm.byIndex(tag.getInt("Realm"));
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 0, state ->
        state.setAndContinue(
          RawAnimation.begin().thenLoop(
            getBlockState().getValue(BossGateBlock.OPEN) ? "opened" : "sealed"
          )
        )
      )
        .triggerableAnim("open", RawAnimation.begin().thenPlay("open"))
        .triggerableAnim("slam", RawAnimation.begin().thenPlay("slam"))
        // The marks in the animation files are only notes.
        .setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
