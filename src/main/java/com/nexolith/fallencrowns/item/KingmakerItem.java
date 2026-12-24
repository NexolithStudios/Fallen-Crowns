package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.Move;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

/** The First King's own sword. Every blow belongs to another realm. */
public class KingmakerItem extends WeaponItem {

  public KingmakerItem(Tier tier, Properties properties) {
    super(WeaponType.GREATSWORD, tier, null, properties);
  }

  @Override
  public void strike(ItemStack stack, LivingEntity target, Move move) {
    Realm realm = Realm.byIndex(
      target.getRandom().nextInt(Realm.values().length)
    );
    realm.strike(target, move.isCharged() ? 2 : 1);
    if (move.isCharged()) {
      SpellEntity.show(Spell.SHOCKWAVE, realm, target, target.position());
    }
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(
      Component.translatable("tooltip.fallencrowns.kingmaker").withStyle(
        ChatFormatting.GOLD
      )
    );
    super.appendHoverText(stack, context, lines, flag);
  }
}
