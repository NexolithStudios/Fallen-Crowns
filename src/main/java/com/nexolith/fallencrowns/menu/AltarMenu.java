package com.nexolith.fallencrowns.menu;

import com.nexolith.fallencrowns.block.entity.AltarBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public class AltarMenu extends AbstractContainerMenu {

  private static final int[][] PLACES = {
    { 48, 35 },
    { 48, 9 },
    { 21, 35 },
    { 75, 35 },
    { 48, 59 },
  };

  private final AltarBlockEntity block;
  private final ContainerData data;

  /** Client side, opened by a packet. */
  public AltarMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
    this(
      id,
      inventory,
      (AltarBlockEntity) inventory.player
        .level()
        .getBlockEntity(buf.readBlockPos()),
      new SimpleContainerData(1)
    );
  }

  public AltarMenu(
    int id,
    Inventory inventory,
    AltarBlockEntity block,
    ContainerData data
  ) {
    super(ModMenus.ALTAR.get(), id);
    this.block = block;
    this.data = data;
    for (int i = 0; i < PLACES.length; i++) {
      addSlot(
        new SlotItemHandler(block.items(), i, PLACES[i][0], PLACES[i][1])
      );
    }
    ModMenus.addInventory(this::addSlot, inventory, 84);
    addDataSlots(data);
  }

  public ItemStack weapon() {
    return slots.getFirst().getItem();
  }

  public int progress() {
    return data.get(0);
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack before = stack.copy();
    boolean moved =
      index < 5
        ? moveItemStackTo(stack, 5, slots.size(), true)
        : AltarBlockEntity.realmOf(stack) != null
          ? moveItemStackTo(stack, 0, 1, false)
          : moveItemStackTo(stack, 1, 5, false);
    if (!moved) return ItemStack.EMPTY;

    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    slot.onTake(player, stack);
    block.setChanged();
    return before;
  }

  @Override
  public boolean stillValid(Player player) {
    return ModMenus.isClose(block, player);
  }
}
