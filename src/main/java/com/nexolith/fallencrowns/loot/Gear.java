package com.nexolith.fallencrowns.loot;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.loot.Bonus.Kind;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.trinket.Trinket;
import com.nexolith.fallencrowns.trinket.TrinketItem;
import com.nexolith.fallencrowns.trinket.Trinkets;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

/** Adds up the bonuses of everything a player wears and holds. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Gear {

  private static final int MOST_WARD = 50;

  public static int bonus(Player player, Bonus bonus) {
    int sum = 0;
    for (EquipmentSlot slot : EquipmentSlot.values()) {
      ItemStack stack = player.getItemBySlot(slot);
      if (counts(stack, slot)) sum += Find.bonus(stack, bonus);
    }
    for (ItemStack stack : Trinkets.of(player)) {
      if (!(stack.getItem() instanceof TrinketItem item)) continue;
      sum += item.trinket.always(bonus) + Find.bonus(stack, bonus);
    }
    return bonus == Bonus.WARD ? Math.min(sum, MOST_WARD) : sum;
  }

  /** The same for bonuses that are in percent. */
  public static float percent(Player player, Bonus bonus) {
    return bonus(player, bonus) / 100F;
  }

  // A helmet in your hand doesn't help.
  private static boolean counts(ItemStack stack, EquipmentSlot slot) {
    if (stack.isEmpty() || slot.isArmor()) return !stack.isEmpty();
    Kind kind = Kind.of(stack.getItem());
    return slot == EquipmentSlot.MAINHAND
      ? kind == Kind.WEAPON || kind == Kind.BOW || kind == Kind.MAGIC
      : kind == Kind.SHIELD || kind == Kind.MAGIC;
  }

  @SubscribeEvent
  static void onEquip(LivingEquipmentChangeEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    refresh(player);
    Find find = Find.of(event.getTo());
    if (
      find != null && find.quality().ordinal() >= Quality.LEGENDARY.ordinal()
    ) {
      Heroes.award(player, "legendary");
    }
  }

  /** What the body itself needs to know. The rest is asked for in fights. */
  public static void refresh(ServerPlayer player) {
    put(
      player,
      Attributes.MAX_HEALTH,
      bonus(player, Bonus.HEALTH),
      Operation.ADD_VALUE
    );
    put(
      player,
      Attributes.MOVEMENT_SPEED,
      percent(player, Bonus.SPEED),
      Operation.ADD_MULTIPLIED_BASE
    );
    put(
      player,
      Attributes.KNOCKBACK_RESISTANCE,
      Trinkets.wears(player, Trinket.HOLD_CLOAK) ? 0.5 : 0,
      Operation.ADD_VALUE
    );
    player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
  }

  private static void put(
    ServerPlayer player,
    Holder<Attribute> attribute,
    double amount,
    Operation operation
  ) {
    player
      .getAttribute(attribute)
      .addOrReplacePermanentModifier(
        new AttributeModifier(FallenCrowns.id("gear"), amount, operation)
      );
  }

  private Gear() {}
}
