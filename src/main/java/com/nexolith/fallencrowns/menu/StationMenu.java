package com.nexolith.fallencrowns.menu;

import com.nexolith.fallencrowns.block.entity.StationBlockEntity;
import com.nexolith.fallencrowns.block.entity.StationBlockEntity.Station;
import com.nexolith.fallencrowns.recipe.StationRecipe;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.SlotItemHandler;

/** The screen of the Royal Forge and of the campfire. */
public class StationMenu extends AbstractContainerMenu {

  private static final int[][] FORGE_SLOTS = {
    { 27, 25 },
    { 27, 51 },
    { 53, 38 },
    { 123, 38 },
  };
  private static final int[][] CAMPFIRE_SLOTS = {
    { 25, 15 },
    { 43, 15 },
    { 25, 33 },
    { 43, 33 },
    { 34, 57 },
    { 109, 24 },
  };

  private final StationBlockEntity block;
  private final ContainerData data;

  /** Client side, opened by a packet. */
  public StationMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
    this(
      id,
      inventory,
      (StationBlockEntity) inventory.player
        .level()
        .getBlockEntity(buf.readBlockPos()),
      new SimpleContainerData(4)
    );
  }

  public StationMenu(
    int id,
    Inventory inventory,
    StationBlockEntity block,
    ContainerData data
  ) {
    super(ModMenus.STATION.get(), id);
    this.block = block;
    this.data = data;
    int[][] places = station() == Station.FORGE ? FORGE_SLOTS : CAMPFIRE_SLOTS;
    for (int i = 0; i < places.length; i++) {
      addSlot(
        new SlotItemHandler(block.items(), i, places[i][0], places[i][1])
      );
    }
    ModMenus.addInventory(this::addSlot, inventory, 84);
    addDataSlots(data);
  }

  public Station station() {
    return block.station();
  }

  /** How much of the arrow is filled, from 0 to 1. */
  public float progress() {
    return data.get(1) == 0 ? 0 : (float) data.get(0) / data.get(1);
  }

  public float burning() {
    if (station() == Station.FORGE) return progress() > 0 ? 1 : 0;
    return data.get(3) == 0 ? 0 : (float) data.get(2) / data.get(3);
  }

  /** What's in the input slots right now. */
  public List<ItemStack> inputs() {
    return slots
      .subList(0, station().inputs)
      .stream()
      .map(Slot::getItem)
      .filter(stack -> !stack.isEmpty())
      .toList();
  }

  /** Clicking a recipe in the list puts its ingredients in. */
  @Override
  public boolean clickMenuButton(Player player, int index) {
    List<StationRecipe> recipes = station().recipes.all(player.level());
    if (index < 0 || index >= recipes.size()) return false;

    for (int input = 0; input < station().inputs; input++) {
      quickMoveStack(player, input);
      if (slots.get(input).hasItem()) return true; // no room to clear it
    }
    List<SizedIngredient> needed = recipes.get(index).ingredients();
    for (int input = 0; input < needed.size(); input++) {
      take(needed.get(input), slots.get(input));
    }
    return true;
  }

  private void take(SizedIngredient needed, Slot input) {
    for (Slot from : slots.subList(station().slots(), slots.size())) {
      ItemStack found = from.getItem();
      ItemStack there = input.getItem();
      int missing = needed.count() - there.getCount();
      if (missing <= 0) return;
      if (!needed.ingredient().test(found)) continue;
      if (
        !there.isEmpty() && !ItemStack.isSameItemSameComponents(there, found)
      ) continue;
      int moved = Math.min(missing, found.getCount());
      input.setByPlayer(found.copyWithCount(there.getCount() + moved));
      from.remove(moved);
    }
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack before = stack.copy();
    int own = station().slots();
    int inputs = station().inputs;

    boolean moved;
    if (index < own) {
      moved = moveItemStackTo(stack, own, slots.size(), true);
    } else {
      moved =
        (station().burns &&
          stack.getBurnTime(RecipeType.SMELTING) > 0 &&
          moveItemStackTo(stack, inputs, inputs + 1, false)) ||
        moveItemStackTo(stack, 0, inputs, false);
    }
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
