package com.nexolith.fallencrowns.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** An item that does one thing right away when you use it. See ItemUses. */
public class UsableItem extends Item {

  @FunctionalInterface
  public interface Use {
    /** Returns false if nothing happened, so it isn't used up. */
    boolean run(ServerPlayer player, ItemStack stack);
  }

  private final Use use;
  private final int cooldown;
  private final boolean consumed;

  public UsableItem(
    Use use,
    int cooldown,
    boolean consumed,
    Properties properties
  ) {
    super(properties);
    this.use = use;
    this.cooldown = cooldown;
    this.consumed = consumed;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    if (player instanceof ServerPlayer server) {
      if (!use.run(server, stack)) return InteractionResultHolder.fail(stack);
      if (cooldown > 0) player.getCooldowns().addCooldown(this, cooldown);
      if (consumed) stack.consume(1, player);
    }
    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(
      Component.translatable(getDescriptionId() + ".desc").withStyle(
        ChatFormatting.GRAY
      )
    );
  }
}
