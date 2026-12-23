package com.nexolith.fallencrowns.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Shows one item. */
public class PedestalBlockEntity extends BlockEntity {

  private ItemStack item = ItemStack.EMPTY;

  public PedestalBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.PEDESTAL.get(), pos, state);
  }

  public ItemStack item() {
    return item;
  }

  public void setItem(ItemStack item) {
    this.item = item;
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
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    if (!item.isEmpty()) tag.put("Item", item.save(registries));
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    item = ItemStack.parseOptional(registries, tag.getCompound("Item"));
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
