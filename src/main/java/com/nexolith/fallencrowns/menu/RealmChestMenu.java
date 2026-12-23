package com.nexolith.fallencrowns.menu;

import com.nexolith.fallencrowns.Realm;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class RealmChestMenu extends AbstractContainerMenu {

  private static final int SIZE = 27;

  public final Realm realm;
  private final Container chest;

  /** Client side, opened by a packet. */
  public RealmChestMenu(
    int id,
    Inventory inventory,
    RegistryFriendlyByteBuf buffer
  ) {
    this(id, inventory, new SimpleContainer(SIZE), readRealm(buffer));
  }

  public RealmChestMenu(
    int id,
    Inventory inventory,
    Container chest,
    Realm realm
  ) {
    super(ModMenus.CHEST.get(), id);
    this.chest = chest;
    this.realm = realm;
    checkContainerSize(chest, SIZE);
    chest.startOpen(inventory.player);
    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < 9; column++) {
        addSlot(
          new Slot(chest, column + row * 9, 8 + column * 18, 18 + row * 18)
        );
      }
    }
    ModMenus.addInventory(this::addSlot, inventory, 86);
  }

  private static Realm readRealm(RegistryFriendlyByteBuf buffer) {
    buffer.readBlockPos();
    return Realm.byIndex(buffer.readVarInt());
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack before = stack.copy();
    boolean moved =
      index < SIZE
        ? moveItemStackTo(stack, SIZE, slots.size(), true)
        : moveItemStackTo(stack, 0, SIZE, false);
    if (!moved) return ItemStack.EMPTY;
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    return before;
  }

  @Override
  public boolean stillValid(Player player) {
    return chest.stillValid(player);
  }

  @Override
  public void removed(Player player) {
    super.removed(player);
    chest.stopOpen(player);
  }
}
