package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.net.ModNetwork;
import java.util.function.Consumer;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Flasks, tonics and bandages: use it up, something good happens. */
public class DrinkItem extends Item {

  private final UseAnim animation;
  private final Consumer<ServerPlayer> effect;

  public DrinkItem(
    UseAnim animation,
    Consumer<ServerPlayer> effect,
    Properties properties
  ) {
    super(properties);
    this.animation = animation;
    this.effect = effect;
  }

  @Override
  public int getUseDuration(ItemStack stack, LivingEntity entity) {
    return 24;
  }

  @Override
  public UseAnim getUseAnimation(ItemStack stack) {
    return animation;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    if (player instanceof ServerPlayer server && animation == UseAnim.DRINK) {
      ModNetwork.animate(server, "drink_flask", 24, false);
    }
    return ItemUtils.startUsingInstantly(level, player, hand);
  }

  @Override
  public ItemStack finishUsingItem(
    ItemStack stack,
    Level level,
    LivingEntity user
  ) {
    if (user instanceof ServerPlayer player) {
      effect.accept(player);
      CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
      player.awardStat(Stats.ITEM_USED.get(this));
    }
    stack.consume(1, user);
    return stack;
  }
}
