package com.nexolith.fallencrowns.block.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Everything a player dropped when they died. */
public class GraveBlockEntity extends BlockEntity {

  private final List<ItemStack> items = new ArrayList<>();

  @Nullable
  private UUID owner;

  private String ownerName = "";
  private int experience;

  public GraveBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.GRAVE.get(), pos, state);
  }

  public void fill(ServerPlayer player, List<ItemStack> drops, int experience) {
    owner = player.getUUID();
    ownerName = player.getGameProfile().getName();
    items.addAll(drops);
    this.experience += experience;
    setChanged();
  }

  public boolean belongsTo(ServerPlayer player) {
    return owner == null || owner.equals(player.getUUID());
  }

  public String ownerName() {
    return ownerName;
  }

  /** Gives it all back. What doesn't fit lands at the player's feet. */
  public void empty(ServerPlayer player) {
    for (ItemStack stack : items) {
      if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
    items.clear();
    player.giveExperiencePoints(experience);
    experience = 0;
  }

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    ListTag list = new ListTag();
    for (ItemStack stack : items) {
      if (!stack.isEmpty()) list.add(stack.save(registries));
    }
    tag.put("Items", list);
    tag.putInt("Experience", experience);
    tag.putString("OwnerName", ownerName);
    if (owner != null) tag.putUUID("Owner", owner);
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    items.clear();
    for (Tag entry : tag.getList("Items", Tag.TAG_COMPOUND)) {
      ItemStack.parse(registries, entry).ifPresent(items::add);
    }
    experience = tag.getInt("Experience");
    ownerName = tag.getString("OwnerName");
    owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
  }
}
