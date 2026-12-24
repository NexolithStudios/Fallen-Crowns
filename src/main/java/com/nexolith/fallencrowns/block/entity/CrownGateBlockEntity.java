package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.CrownGateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Holds the crowns of a gate. */
public class CrownGateBlockEntity
  extends BlockEntity
  implements GeoBlockEntity
{

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final NonNullList<ItemStack> crowns = NonNullList.withSize(
    Realm.values().length,
    ItemStack.EMPTY
  );
  private boolean opening;

  public CrownGateBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.CROWN_GATE.get(), pos, state);
  }

  public ItemStack crown(Realm realm) {
    return crowns.get(realm.ordinal());
  }

  public void setCrown(Realm realm, ItemStack crown) {
    crowns.set(realm.ordinal(), crown);
    setChanged();
    if (level != null) {
      level.sendBlockUpdated(
        worldPosition,
        getBlockState(),
        getBlockState(),
        3
      );
    }
  }

  public NonNullList<ItemStack> crowns() {
    return crowns;
  }

  public int count() {
    return (int) crowns
      .stream()
      .filter(crown -> !crown.isEmpty())
      .count();
  }

  public boolean isComplete() {
    return count() == crowns.size();
  }

  // ---- the show ----

  public boolean isOpening() {
    return opening;
  }

  public void open() {
    opening = true;
    triggerAnim("main", "open");
  }

  public void opened() {
    opening = false;
  }

  public void close() {
    triggerAnim("main", "close");
  }

  /** All crowns are in, but the way isn't open: somebody left in between. */
  @Override
  public void onLoad() {
    super.onLoad();
    if (
      level != null &&
      !level.isClientSide &&
      isComplete() &&
      !getBlockState().getValue(CrownGateBlock.OPEN)
    ) level.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 0, state ->
        state.setAndContinue(
          RawAnimation.begin().thenLoop(
            getBlockState().getValue(CrownGateBlock.OPEN) ? "opened" : "closed"
          )
        )
      )
        .triggerableAnim("open", RawAnimation.begin().thenPlay("open"))
        .triggerableAnim("close", RawAnimation.begin().thenPlay("close"))
        // The marks in the animation files are only notes.
        .setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }

  // ---- saving ----

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    ContainerHelper.saveAllItems(tag, crowns, registries);
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    crowns.clear();
    ContainerHelper.loadAllItems(tag, crowns, registries);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveWithoutMetadata(registries);
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
