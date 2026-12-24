package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.RealmChestBlock;
import com.nexolith.fallencrowns.menu.RealmChestMenu;
import com.nexolith.fallencrowns.sound.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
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

  // What it was like on the first day, for the next age.
  @Nullable
  private ResourceKey<LootTable> origin;

  private boolean wasLocked;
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
    changed();
  }

  /** A new age: full again, and locked again if it was. */
  public void refill() {
    if (origin == null || !(level instanceof ServerLevel server)) return;
    if (items.stream().allMatch(ItemStack::isEmpty)) {
      setLootTable(origin, server.random.nextLong());
    } else {
      // Somebody keeps things in here. They stay where they are.
      LootParams params = new LootParams.Builder(server)
        .withParameter(LootContextParams.ORIGIN, worldPosition.getCenter())
        .create(LootContextParamSets.CHEST);
      server
        .getServer()
        .reloadableRegistries()
        .getLootTable(origin)
        .fill(this, params, server.random.nextLong());
    }
    locked = wasLocked;
    changed();
  }

  @Override
  public void unpackLootTable(@Nullable Player player) {
    if (getLootTable() != null) origin = getLootTable();
    super.unpackLootTable(player);
  }

  private void changed() {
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
      ModSounds.CHEST_OPEN.get(),
      SoundSource.BLOCKS,
      1,
      1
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
      ModSounds.CHEST_CLOSE.get(),
      SoundSource.BLOCKS,
      1,
      1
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
    if (origin == null) return;
    tag.putString("Origin", origin.location().toString());
    tag.putBoolean("WasLocked", wasLocked);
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
    if (tag.contains("Origin")) {
      origin = ResourceKey.create(
        Registries.LOOT_TABLE,
        ResourceLocation.parse(tag.getString("Origin"))
      );
      wasLocked = tag.getBoolean("WasLocked");
    } else if (getLootTable() != null) {
      origin = getLootTable();
      wasLocked = locked;
    }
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
