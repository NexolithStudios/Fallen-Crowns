package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.magic.Casting;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.skill.SkillEffects;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Holds the realm's two big spells. Sneaking and right clicking turns the page. */
public class TomeItem extends GeoMagicItem {

  public TomeItem(Realm realm, Properties properties) {
    super(realm, properties.stacksTo(1));
  }

  public static int page(ItemStack stack) {
    return stack.getOrDefault(ModComponents.PAGE.get(), 0);
  }

  public Spell spell(ItemStack stack) {
    return Spell.pages(realm).get(page(stack));
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    if (player.isShiftKeyDown()) {
      stack.set(ModComponents.PAGE.get(), 1 - page(stack));
      player.playSound(ModSounds.PAGE.get(), 1, 1);
      player.displayClientMessage(name(spell(stack)), true);
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    if (!(player instanceof ServerPlayer caster)) {
      return InteractionResultHolder.consume(stack);
    }

    Spell spell = spell(stack);
    float power = 1 + realm.tier() * 0.05F;
    if (
      !Casting.begin(caster, "tome_cast", 18, 9, who ->
        Casting.cast(who, spell, power)
      )
    ) return InteractionResultHolder.pass(stack);

    playCast(caster, stack);
    player
      .getCooldowns()
      .addCooldown(this, SkillEffects.recharge(player, spell.cooldown));
    return InteractionResultHolder.consume(stack);
  }

  private Component name(Spell spell) {
    return Component.translatable("spell.fallencrowns." + spell.id).withColor(
      realm.color
    );
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    for (Spell spell : Spell.pages(realm)) {
      lines.add(
        Component.literal(spell == spell(stack) ? "> " : "  ").append(
          name(spell)
        )
      );
    }
    lines.add(
      Component.translatable("tooltip.fallencrowns.tome").withStyle(
        ChatFormatting.GRAY
      )
    );
  }
}
