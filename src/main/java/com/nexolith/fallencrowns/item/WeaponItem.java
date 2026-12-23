package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.MeleeWeapon;
import com.nexolith.fallencrowns.combat.Move;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Every melee weapon. Iron ones have no realm. */
public class WeaponItem extends SwordItem implements MeleeWeapon {

  public final WeaponType type;

  @Nullable
  public final Realm realm;

  public WeaponItem(
    WeaponType type,
    Tier tier,
    @Nullable Realm realm,
    Properties properties
  ) {
    super(tier, properties.attributes(type.attributes(tier)));
    this.type = type;
    this.realm = realm;
  }

  public static boolean isAwakened(ItemStack stack) {
    return stack.getOrDefault(ModComponents.AWAKENED.get(), false);
  }

  @Override
  public List<Move> combo() {
    return type.combo;
  }

  @Override
  public Move charge() {
    return type.charge;
  }

  @Override
  public Move charged() {
    return type.charged;
  }

  /** Extra damage from awakening and sharpening. Uses up one sharpened hit. */
  @Override
  public float bonusDamage(ItemStack stack) {
    float bonus = isAwakened(stack) ? 3 : 0;
    int sharpened = stack.getOrDefault(ModComponents.SHARPENED.get(), 0);
    if (sharpened > 0) {
      bonus += stack.getOrDefault(ModComponents.EDGE.get(), 1);
      stack.set(ModComponents.SHARPENED.get(), sharpened - 1);
    }
    return bonus;
  }

  @Override
  public void strike(ItemStack stack, LivingEntity target, Move move) {
    if (realm == null) return;
    if (move.isCharged() || isAwakened(stack)) {
      realm.strike(target, isAwakened(stack) ? 2 : 1);
    }
  }

  @Override
  public boolean isFoil(ItemStack stack) {
    return super.isFoil(stack) && !isAwakened(stack);
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    if (realm != null) {
      lines.add(
        Component.translatable(
          "tooltip.fallencrowns.strike." + realm.id
        ).withColor(realm.color)
      );
      lines.add(
        Component.translatable(
          isAwakened(stack)
            ? "tooltip.fallencrowns.awakened"
            : "tooltip.fallencrowns.not_awakened"
        ).withStyle(
          isAwakened(stack) ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY
        )
      );
    }
    int sharpened = stack.getOrDefault(ModComponents.SHARPENED.get(), 0);
    if (sharpened > 0) {
      lines.add(
        Component.translatable(
          "tooltip.fallencrowns.sharpened",
          stack.getOrDefault(ModComponents.EDGE.get(), 1),
          sharpened
        ).withStyle(ChatFormatting.AQUA)
      );
    }
  }
}
