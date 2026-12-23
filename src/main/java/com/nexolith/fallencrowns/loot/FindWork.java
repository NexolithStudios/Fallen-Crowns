package com.nexolith.fallencrowns.loot;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.block.ModBlocks;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.particle.ModParticles;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Sneak and use a find on a Royal Forge to break it down. On an Awakening Altar
 * it gets new bonuses, or a better quality for crown shards in the other hand.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class FindWork {

  private static final int SURE_TICKS = 60;

  /** Who already used what once, and until when the second time counts. */
  private static final Map<ServerPlayer, Asked> ASKED = new WeakHashMap<>();

  private record Asked(ItemStack stack, long until) {}

  @SubscribeEvent
  static void onUse(PlayerInteractEvent.RightClickBlock event) {
    ItemStack stack = event.getItemStack();
    Find find = Find.of(stack);
    if (
      find == null ||
      event.getHand() != InteractionHand.MAIN_HAND ||
      !event.getEntity().isShiftKeyDown()
    ) return;
    BlockState block = event.getLevel().getBlockState(event.getPos());
    boolean forge = block.is(ModBlocks.ROYAL_FORGE.get());
    if (!forge && !block.is(ModBlocks.AWAKENING_ALTAR.get())) return;

    event.setCanceled(true);
    event.setCancellationResult(InteractionResult.SUCCESS);
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    if (forge) breakDown(player, stack, find, event.getPos());
    else change(player, stack, find, event.getPos());
  }

  private static void breakDown(
    ServerPlayer player,
    ItemStack stack,
    Find find,
    BlockPos at
  ) {
    long now = player.level().getGameTime();
    Asked asked = ASKED.get(player);
    if (asked == null || asked.stack() != stack || asked.until() < now) {
      ASKED.put(player, new Asked(stack, now + SURE_TICKS));
      tell(player, Component.translatable("message.fallencrowns.break_down"));
      return;
    }
    ASKED.remove(player);
    Realm realm = Find.realm(stack.getItem());
    Item metal =
      realm == null ? Items.IRON_NUGGET : ModItems.get(realm.metal + "_nugget");
    stack.shrink(1);
    give(player, metal, 4 + player.getRandom().nextInt(6));
    give(
      player,
      ModItems.get("awakening_dust"),
      Math.max(find.quality().dust, player.getRandom().nextInt(2))
    );
    effects(player, at, realm, SoundEvents.ANVIL_USE);
  }

  private static void give(ServerPlayer player, Item item, int count) {
    if (count == 0) return;
    ItemStack stack = new ItemStack(item, count);
    if (!player.getInventory().add(stack)) player.drop(stack, false);
  }

  private static void change(
    ServerPlayer player,
    ItemStack stack,
    Find find,
    BlockPos at
  ) {
    Quality quality = find.quality();
    Item shard = ModItems.get("crown_shard");
    boolean better =
      player.getOffhandItem().is(shard) && quality != Quality.LEGENDARY;
    Item paid = better ? shard : ModItems.get("awakening_dust");
    int price = better ? quality.upgradePrice() : quality.rerollPrice();
    if (!player.isCreative() && player.getInventory().countItem(paid) < price) {
      tell(
        player,
        Component.translatable(
          "message.fallencrowns.needs_items",
          price,
          paid.getDescription()
        )
      );
      return;
    }
    if (!player.isCreative()) {
      player
        .getInventory()
        .clearOrCountMatchingItems(
          item -> item.is(paid),
          price,
          player.inventoryMenu.getCraftSlots()
        );
    }
    Find.roll(
      stack,
      better ? Quality.values()[quality.ordinal() + 1] : quality,
      player.getRandom()
    );
    tell(player, stack.getHoverName());
    effects(
      player,
      at,
      Find.realm(stack.getItem()),
      SoundEvents.ENCHANTMENT_TABLE_USE
    );
  }

  private static void tell(ServerPlayer player, Component message) {
    player.displayClientMessage(message, true);
  }

  private static void effects(
    ServerPlayer player,
    BlockPos at,
    Realm realm,
    SoundEvent sound
  ) {
    player.level().playSound(null, at, sound, SoundSource.BLOCKS, 1, 1.1F);
    player
      .serverLevel()
      .sendParticles(
        ModParticles.of(realm == null ? Realm.HOLD : realm, "spark"),
        at.getX() + 0.5,
        at.getY() + 1.2,
        at.getZ() + 0.5,
        24,
        0.3,
        0.2,
        0.3,
        0.05
      );
  }

  private FindWork() {}
}
