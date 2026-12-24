package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.jetbrains.annotations.Nullable;

/** Raising it right before a hit parries, which staggers the attacker. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public class RealmShieldItem extends ShieldItem {

  private static final int PARRY_TICKS = 13;

  @Nullable
  public final Realm realm;

  public RealmShieldItem(@Nullable Realm realm, Properties properties) {
    super(
      properties.durability(realm == null ? 400 : 500 + realm.tier() * 150)
    );
    this.realm = realm;
  }

  @SubscribeEvent
  static void onBlock(LivingShieldBlockEvent event) {
    if (
      !event.getBlocked() ||
      !(event.getEntity() instanceof ServerPlayer player) ||
      !(player.getUseItem().getItem() instanceof RealmShieldItem shield) ||
      player.getTicksUsingItem() >
        PARRY_TICKS * (1 + Heroes.percent(player, Skill.QUICK_GUARD))
    ) return;

    event.setShieldDamage(0);
    ModNetwork.animate(player, "shield_parry", 10, false);
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        ModSounds.PARRY.get(),
        SoundSource.PLAYERS,
        1,
        1
      );
    if (
      event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker
    ) {
      Stagger.hit(attacker, attacker.getMaxHealth() > 100 ? 45 : 1000);
      float back = Heroes.percent(player, Skill.RIPOSTE);
      if (back > 0) {
        attacker.hurt(
          player.damageSources().playerAttack(player),
          back * (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE)
        );
      }
      if (shield.realm != null) {
        boolean awakened = WeaponItem.isAwakened(player.getUseItem());
        shield.realm.strike(attacker, awakened ? 3 : 1);
      }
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
      Component.translatable("tooltip.fallencrowns.shield").withStyle(
        ChatFormatting.GRAY
      )
    );
    if (realm == null) return;
    lines.add(
      Component.translatable(
        "tooltip.fallencrowns.strike." + realm.id
      ).withColor(realm.color)
    );
    if (WeaponItem.isAwakened(stack)) {
      lines.add(
        Component.translatable("tooltip.fallencrowns.awakened").withStyle(
          ChatFormatting.LIGHT_PURPLE
        )
      );
    }
  }
}
