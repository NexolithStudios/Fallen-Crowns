package com.nexolith.fallencrowns.menu;

import com.mojang.datafixers.util.Pair;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.trinket.Trinket;
import com.nexolith.fallencrowns.trinket.TrinketItem;
import com.nexolith.fallencrowns.trinket.Trinkets;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Your armor, your trinkets and your inventory on one screen. */
public class HeroMenu extends AbstractContainerMenu {

  private static final List<EquipmentSlot> ARMOR = List.of(
    EquipmentSlot.HEAD,
    EquipmentSlot.CHEST,
    EquipmentSlot.LEGS,
    EquipmentSlot.FEET
  );
  private static final List<ResourceLocation> EMPTY_ARMOR = List.of(
    InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
    InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
    InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
    InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
  );
  private static final int SHIELD_SLOT = 40;
  private static final int FIRST_ARMOR = 36;

  private static final int WORN = 9; // armor, shield and trinkets

  public HeroMenu(int id, Inventory inventory) {
    super(ModMenus.HERO.get(), id);
    Player player = inventory.player;
    for (int i = 0; i < ARMOR.size(); i++) {
      EquipmentSlot place = ARMOR.get(i);
      addSlot(
        new WornSlot(
          inventory,
          FIRST_ARMOR + place.getIndex(),
          8,
          18 + i * 18,
          EMPTY_ARMOR.get(i),
          stack -> stack.canEquip(place, player)
        ) {
          @Override
          public void setByPlayer(ItemStack stack, ItemStack old) {
            player.onEquipItem(place, old, stack);
            super.setByPlayer(stack, old);
          }
        }
      );
    }
    addSlot(
      new WornSlot(
        inventory,
        SHIELD_SLOT,
        8,
        94,
        InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD,
        stack -> true
      )
    );
    Container worn =
      player instanceof ServerPlayer server
        ? new Worn(server)
        : new SimpleContainer(Trinkets.SLOTS.size());
    for (int i = 0; i < Trinkets.SLOTS.size(); i++) {
      Trinket.Slot kind = Trinkets.SLOTS.get(i);
      addSlot(
        new WornSlot(
          worn,
          i,
          84,
          18 + i * 18 + (i > 1 ? 4 : 0),
          FallenCrowns.id("item/slot/" + kind.id),
          stack ->
            stack.getItem() instanceof TrinketItem item &&
            item.trinket.slot == kind
        )
      );
    }
    ModMenus.addInventory(this::addSlot, inventory, 122);
  }

  public static void open(ServerPlayer player) {
    player.openMenu(
      new SimpleMenuProvider(
        (id, inventory, who) -> new HeroMenu(id, inventory),
        Component.translatable("gui.fallencrowns.hero")
      )
    );
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack before = stack.copy();
    boolean moved =
      index < WORN
        ? moveItemStackTo(stack, WORN, slots.size(), false)
        : wear(stack) ||
          (index < slots.size() - 9
            ? moveItemStackTo(stack, slots.size() - 9, slots.size(), false)
            : moveItemStackTo(stack, WORN, slots.size() - 9, false));
    if (!moved) return ItemStack.EMPTY;
    slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
    slot.onTake(player, stack);
    return before;
  }

  // The shield slot takes everything, so it never gets anything by itself.
  private boolean wear(ItemStack stack) {
    int shield = ARMOR.size();
    return (
      moveItemStackTo(stack, 0, shield, false) ||
      moveItemStackTo(stack, shield + 1, WORN, false)
    );
  }

  @Override
  public boolean stillValid(Player player) {
    return true;
  }

  private static class WornSlot extends Slot {

    private final ResourceLocation empty;
    private final Predicate<ItemStack> fits;

    WornSlot(
      Container container,
      int index,
      int x,
      int y,
      ResourceLocation empty,
      Predicate<ItemStack> fits
    ) {
      super(container, index, x, y);
      this.empty = empty;
      this.fits = fits;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
      return fits.test(stack);
    }

    // Cursed armor doesn't come off.
    @Override
    public boolean mayPickup(Player player) {
      return (
        player.isCreative() ||
        !EnchantmentHelper.has(
          getItem(),
          EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE
        )
      );
    }

    @Override
    public int getMaxStackSize() {
      return container instanceof Inventory && getContainerSlot() == SHIELD_SLOT
        ? super.getMaxStackSize()
        : 1;
    }

    @Override
    public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
      return Pair.of(InventoryMenu.BLOCK_ATLAS, empty);
    }
  }

  /** The trinkets as a container, so that slots can work with them. */
  private record Worn(ServerPlayer player) implements Container {
    @Override
    public int getContainerSize() {
      return Trinkets.SLOTS.size();
    }

    @Override
    public boolean isEmpty() {
      return Trinkets.of(player).stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
      return Trinkets.in(player, slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
      return count <= 0 ? ItemStack.EMPTY : removeItemNoUpdate(slot);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
      ItemStack stack = getItem(slot);
      Trinkets.set(player, slot, ItemStack.EMPTY);
      return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
      Trinkets.set(player, slot, stack);
    }

    @Override
    public void setChanged() {}

    @Override
    public boolean stillValid(Player player) {
      return true;
    }

    @Override
    public void clearContent() {
      for (int i = 0; i < getContainerSize(); i++) {
        Trinkets.set(player, i, ItemStack.EMPTY);
      }
    }
  }
}
