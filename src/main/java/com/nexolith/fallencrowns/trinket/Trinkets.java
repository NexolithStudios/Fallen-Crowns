package com.nexolith.fallencrowns.trinket;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.trinket.Trinket.Slot;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What a player wears besides armor. Like armor, it stays with them in death. */
public final class Trinkets {

  /** One amulet, one cloak and two rings, in this order. */
  public static final List<Slot> SLOTS = List.of(
    Slot.AMULET,
    Slot.CLOAK,
    Slot.RING,
    Slot.RING
  );

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  // Everyone around has to know, or they couldn't see your cloak.
  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<List<ItemStack>>
  > WORN = ATTACHMENTS.register("trinkets", () ->
    AttachmentType.builder(() ->
      List.of(
        ItemStack.EMPTY,
        ItemStack.EMPTY,
        ItemStack.EMPTY,
        ItemStack.EMPTY
      )
    )
      .serialize(ItemStack.OPTIONAL_CODEC.listOf())
      .copyOnDeath()
      .sync(ItemStack.OPTIONAL_LIST_STREAM_CODEC)
      .build()
  );

  public static List<ItemStack> of(Player player) {
    return player.getData(WORN);
  }

  public static ItemStack in(Player player, int slot) {
    return slot < of(player).size() ? of(player).get(slot) : ItemStack.EMPTY;
  }

  public static void set(ServerPlayer player, int slot, ItemStack stack) {
    List<ItemStack> worn = new ArrayList<>(of(player));
    while (worn.size() < SLOTS.size()) worn.add(ItemStack.EMPTY);
    worn.set(slot, stack);
    player.setData(WORN, List.copyOf(worn));
    Gear.refresh(player);
  }

  /** Puts it into a free slot, or swaps it with what is there. */
  static ItemStack wear(ServerPlayer player, ItemStack stack) {
    Slot kind = ((TrinketItem) stack.getItem()).trinket.slot;
    int place = SLOTS.indexOf(kind);
    int last = SLOTS.lastIndexOf(kind);
    if (!in(player, place).isEmpty() && in(player, last).isEmpty()) {
      place = last;
    }
    ItemStack old = in(player, place);
    set(player, place, stack);
    return old.copy();
  }

  public static boolean wears(Player player, Trinket trinket) {
    for (ItemStack stack : of(player)) {
      if (
        stack.getItem() instanceof TrinketItem item && item.trinket == trinket
      ) return true;
    }
    return false;
  }

  private Trinkets() {}
}
