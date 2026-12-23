package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;

/** Better metal, harder shots. The realm rubs off on every arrow. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public class RealmBowItem extends BowItem {

  @Nullable
  public final Realm realm;

  public RealmBowItem(@Nullable Realm realm, Properties properties) {
    super(
      properties.durability(realm == null ? 420 : 500 + realm.tier() * 120)
    );
    this.realm = realm;
  }

  @Override
  public AbstractArrow customArrow(
    AbstractArrow arrow,
    ItemStack ammo,
    ItemStack bow
  ) {
    double bonus = realm == null ? 0.3 : 0.5 + realm.tier() * 0.3;
    if (WeaponItem.isAwakened(bow)) bonus += 1;
    arrow.setBaseDamage(arrow.getBaseDamage() + bonus);
    return arrow;
  }

  @SubscribeEvent
  static void onArrowHit(LivingIncomingDamageEvent event) {
    if (
      event.getSource().getDirectEntity() instanceof AbstractArrow arrow &&
      arrow.getWeaponItem() != null &&
      arrow.getWeaponItem().getItem() instanceof RealmBowItem bow &&
      bow.realm != null
    ) {
      LivingEntity target = event.getEntity();
      bow.realm.strike(
        target,
        WeaponItem.isAwakened(arrow.getWeaponItem()) ? 2 : 1
      );
    }
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    if (realm == null) return;
    lines.add(
      Component.translatable(
        "tooltip.fallencrowns.strike." + realm.id
      ).withColor(realm.color)
    );
    boolean awakened = WeaponItem.isAwakened(stack);
    lines.add(
      Component.translatable(
        awakened
          ? "tooltip.fallencrowns.awakened"
          : "tooltip.fallencrowns.not_awakened"
      ).withStyle(awakened ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY)
    );
  }
}
