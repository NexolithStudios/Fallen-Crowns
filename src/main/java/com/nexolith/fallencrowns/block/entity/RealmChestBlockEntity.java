package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.RealmChestBlock;
import com.nexolith.fallencrowns.menu.RealmChestMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A chest with 27 slots that can be locked. */
public class RealmChestBlockEntity
  extends RandomizableContainerBlockEntity
  implements GeoBlockEntity
{

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private NonNullList<ItemStack> items = NonNullList.withSize(
    27,
    ItemStack.EMPTY
  );
  private boolean locked;
  private int viewers;

  public RealmChestBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.CHEST.get(), pos, state);
  }

  public Realm realm() {
    return getBlockState().getBlock() instanceof RealmChestBlock chest
      ? chest.realm
      : Realm.HOLD;
  }

  public boolean isLocked() {
    return locked;
  }

  public void unlock() {
    locked = false;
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

  @Override
  public int getContainerSize() {
    return items.size();
  }

  @Override
  protected NonNullList<ItemStack> getItems() {
    return items;
  }

  @Override
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }

  @Override
  protected Component getDefaultName() {
    return getBlockState().getBlock().getName();
  }

  @Override
  protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
    return new RealmChestMenu(id, inventory, this, realm());
  }

  // Hoppers can't get in either.
  @Override
  public boolean canTakeItem(Container target, int slot, ItemStack stack) {
    return !locked;
  }

  @Override
  public void startOpen(Player player) {
    if (level == null || player.isSpectator() || viewers++ > 0) return;
    triggerAnim("main", "open");
    level.playSound(
      null,
      worldPosition,
      SoundEvents.CHEST_OPEN,
      SoundSource.BLOCKS,
      0.7F,
      0.8F
    );
  }

  @Override
  public void stopOpen(Player player) {
    if (level == null || player.isSpectator()) return;
    viewers = Math.max(0, viewers - 1);
    if (viewers > 0) return;
    triggerAnim("main", "close");
    level.playSound(
      null,
      worldPosition,
      SoundEvents.CHEST_CLOSE,
      SoundSource.BLOCKS,
      0.7F,
      0.8F
    );
  }

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    if (!trySaveLootTable(tag)) {
      ContainerHelper.saveAllItems(tag, items, registries);
    }
    tag.putBoolean("Locked", locked);
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    if (!tryLoadLootTable(tag)) {
      ContainerHelper.loadAllItems(tag, items, registries);
    }
    locked = tag.getBoolean("Locked");
  }

  // The client only has to know about the lock.
  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    CompoundTag tag = new CompoundTag();
    tag.putBoolean("Locked", locked);
    return tag;
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 2, state ->
        state.setAndContinue(
          RawAnimation.begin().thenLoop(locked ? "locked" : "idle")
        )
      )
        .triggerableAnim("open", RawAnimation.begin().thenPlayAndHold("open"))
        .triggerableAnim("close", RawAnimation.begin().thenPlay("close"))
        // The marks in the animation files are only notes.
        .setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
