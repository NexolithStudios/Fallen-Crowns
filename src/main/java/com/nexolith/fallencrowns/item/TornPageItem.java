package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.story.Tales;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Something that somebody in one of the realms wrote down, long ago. */
public class TornPageItem extends UsableItem {

  public TornPageItem(Properties properties) {
    super(TornPageItem::read, 10, true, properties);
  }

  /** Copies the next unknown page of its realm into the journal. */
  private static boolean read(ServerPlayer player, ItemStack stack) {
    Realm from = stack.get(ModComponents.REALM);
    for (Realm realm : Realm.values()) {
      if (from != null && from != realm) continue;
      // The last one is in the pocket of the ruler.
      for (int page = 1; page < Tales.PAGES; page++) {
        if (Tales.find(player, realm.id + "_" + page)) return true;
      }
    }
    player.displayClientMessage(
      Component.translatable("message.fallencrowns.known_page"),
      true
    );
    return false;
  }

  @Override
  public Component getName(ItemStack stack) {
    Realm realm = stack.get(ModComponents.REALM);
    return realm == null
      ? super.getName(stack)
      : Component.translatable(
          getDescriptionId() + ".of",
          Component.translatable("realm.fallencrowns." + realm.id)
        );
  }
}
